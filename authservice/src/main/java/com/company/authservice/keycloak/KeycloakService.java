package com.company.authservice.keycloak;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.AuthResponse;
import com.company.authservice.auth.PasswordlessOtpRequest;
import com.company.authservice.auth.PasswordlessRequest;
import com.company.authservice.auth.RefreshRequest;
import com.company.authservice.shared.Error;
import com.company.authservice.user.ChangePasswordRequest;
import com.company.authservice.user.ResetPasswordOtpRequest;
import com.company.authservice.user.ResetPasswordRequest;
import com.company.authservice.user.SaveUserRequest;
import com.company.authservice.user.UserResponse;
import com.company.starter.exception.ApplicationException;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpService;
import com.company.starter.otp.ValidateOtpRequest;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;

import java.text.ParseException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@RequiredArgsConstructor
@Service
public class KeycloakService {
    private static final String PASSWORDLESS_AUTH = "PASSWORDLESS_AUTH";
    private static final String PASSWORD_RESET = "PASSWORD_RESET";
    private final KeycloakAdminClient keycloakAdminClient;
    private final KeycloakTokenClient keycloakTokenClient;
    private final KeycloakProperties keycloakProperties;
    private final JwtDecoder jwtDecoder;
    private final OtpService otpService;

    public AuthResponse auth(final AuthRequest request) {
        return token("password", keycloakProperties.clientId(), keycloakProperties.clientSecret(), Map.of("username", request.login(), "password", request.password()));
    }

    public void passwordless(final PasswordlessOtpRequest request) {
        otp(PASSWORDLESS_AUTH, request.login());
    }

    public AuthResponse passwordless(final PasswordlessRequest request) {
        try {
            otpService.validate(new ValidateOtpRequest(PASSWORDLESS_AUTH, request.login(), request.otp()));
        } catch (final ApplicationException _) {
            throw Error.INVALID_CREDENTIALS.exception();
        }

        return token("password", keycloakProperties.passwordlessClientId(), keycloakProperties.passwordlessClientSecret(), Map.of("username", request.login()));
    }

    public AuthResponse refresh(final RefreshRequest request) {
        try {
            final var clientId = SignedJWT.parse(request.refreshToken()).getJWTClaimsSet().getStringClaim("azp");
            final var passwordless = keycloakProperties.passwordlessClientId().equals(clientId);
            if (!passwordless && !keycloakProperties.clientId().equals(clientId)) throw Error.INVALID_CREDENTIALS.exception();
            final var clientSecret = passwordless ? keycloakProperties.passwordlessClientSecret() : keycloakProperties.clientSecret();
            return token("refresh_token", clientId, clientSecret, Map.of("refresh_token", request.refreshToken()));
        } catch (final ParseException _) {
            throw Error.INVALID_CREDENTIALS.exception();
        }
    }

    public void logout(final UUID id) {
        keycloakAdminClient.logout(id);
    }

    public UUID save(final SaveUserRequest request) {
        try {
            return create(request);
        } catch (final HttpClientErrorException.Conflict _) {
            keycloakAdminClient.delete(single(request.username(), request.email()).filter(KeycloakUser::replaceable).orElseThrow(Error.USER_ALREADY_EXISTS::exception).id());
            return create(request);
        }
    }

    public Optional<UserResponse> get(final UUID id) {
        return Optional
            .ofNullable(keycloakAdminClient.get(id))
            .filter(user -> user.id() != null)
            .map(user -> new UserResponse(user.id(), user.username(), user.email(), Boolean.TRUE.equals(user.emailVerified()), Boolean.TRUE.equals(user.enabled())));
    }

    public void verify(final UUID id) {
        keycloakAdminClient.update(id, KeycloakUser.builder().emailVerified(true).build());
    }

    public void enable(final UUID id) {
        keycloakAdminClient.update(id, KeycloakUser.builder().enabled(true).build());
    }

    public void disable(final UUID id) {
        keycloakAdminClient.update(id, KeycloakUser.builder().enabled(false).build());
    }

    public void delete(final UUID id) {
        keycloakAdminClient.delete(id);
    }

    public void changePassword(final ChangePasswordRequest request) {
        final var username = Optional.ofNullable(keycloakAdminClient.get(request.id())).map(KeycloakUser::username).orElseThrow(Error.INVALID_CREDENTIALS::exception);
        final var subject = jwtDecoder.decode(auth(new AuthRequest(username, request.currentPassword())).accessToken()).getSubject();
        if (!request.id().toString().equals(subject)) throw Error.INVALID_CREDENTIALS.exception();
        password(request.id(), request.newPassword());
    }

    public void resetPassword(final ResetPasswordOtpRequest request) {
        otp(PASSWORD_RESET, request.login());
    }

    public void resetPassword(final ResetPasswordRequest request) {
        otpService.validate(new ValidateOtpRequest(PASSWORD_RESET, request.login(), request.otp()));
        password(verified(request.login()).orElseThrow(Error.INVALID_CREDENTIALS::exception).id(), request.newPassword());
    }

    private AuthResponse token(final String grantType, final String clientId, final String clientSecret, final Map<String, String> parameters) {
        final var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", grantType);
        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.setAll(parameters);

        try {
            final var token = keycloakTokenClient.token(form);
            return new AuthResponse(token.accessToken(), token.expiresIn(), token.refreshToken(), token.refreshExpiresIn());
        } catch (final HttpClientErrorException.BadRequest | HttpClientErrorException.Unauthorized _) {
            throw Error.INVALID_CREDENTIALS.exception();
        }
    }

    private UUID create(final SaveUserRequest request) {
        return UUID.fromString(StringUtils.getFilename(keycloakAdminClient.create(KeycloakUser.create(request)).getHeaders().getLocation().getPath()));
    }

    private void otp(final String type, final String login) {
        verified(login).ifPresent(user -> {
            final var otp = otpService.generate(new GenerateOtpRequest(type, login));
        });
    }

    private Optional<KeycloakUser> verified(final String login) {
        return single(login, login).filter(user -> Boolean.TRUE.equals(user.emailVerified()));
    }

    private Optional<KeycloakUser> single(final String username, final String email) {
        final var users = Stream.concat(keycloakAdminClient.searchByUsername(username).stream(), keycloakAdminClient.searchByEmail(email).stream()).distinct().toList();
        return users.size() == 1 ? Optional.of(users.getFirst()) : Optional.empty();
    }

    private void password(final UUID id, final String password) {
        keycloakAdminClient.resetPassword(id, KeycloakCredential.password(password));
        keycloakAdminClient.logout(id);
    }
}
