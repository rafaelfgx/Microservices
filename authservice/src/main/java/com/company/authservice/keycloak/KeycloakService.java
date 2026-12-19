package com.company.authservice.keycloak;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.AuthResponse;
import com.company.authservice.auth.PasswordlessOtpRequest;
import com.company.authservice.auth.PasswordlessRequest;
import com.company.authservice.auth.RefreshRequest;
import com.company.authservice.shared.Error;
import com.company.authservice.user.ResetPasswordOtpRequest;
import com.company.authservice.user.ResetPasswordRequest;
import com.company.authservice.user.SaveUserRequest;
import com.company.authservice.user.UpdateEmailRequest;
import com.company.authservice.user.UpdatePasswordRequest;
import com.company.authservice.user.UserResponse;
import com.company.starter.exception.ApplicationException;
import com.company.starter.notification.NotificationService;
import com.company.starter.notification.OtpEmailRequest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpError;
import com.company.starter.otp.OtpService;
import com.company.starter.otp.ValidateOtpRequest;
import com.nimbusds.jwt.SignedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;

import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@RequiredArgsConstructor
@Service
public class KeycloakService {
    private static final String ADMIN = "admin";
    private static final String PASSWORDLESS_AUTH = "PASSWORDLESS_AUTH";
    private static final String PASSWORD_RESET = "PASSWORD_RESET";
    private final KeycloakAdminClient keycloakAdminClient;
    private final KeycloakTokenClient keycloakTokenClient;
    private final KeycloakProperties keycloakProperties;
    private final JwtDecoder jwtDecoder;
    private final OtpService otpService;
    private final NotificationService notificationService;

    public AuthResponse auth(final AuthRequest request) {
        return token("password", keycloakProperties.clientId(), keycloakProperties.clientSecret(), Map.of("username", request.login(), "password", request.password()));
    }

    @Transactional
    public UUID passwordless(final PasswordlessOtpRequest request) {
        return otp(PASSWORDLESS_AUTH, request.login());
    }

    public AuthResponse passwordless(final PasswordlessRequest request) {
        final var user = verified(request.login()).orElseThrow(Error.INVALID_CREDENTIALS::exception);

        try {
            otpService.validate(new ValidateOtpRequest(PASSWORDLESS_AUTH, key(request.otpId(), user), request.otp()));
        } catch (final ApplicationException _) {
            throw Error.INVALID_CREDENTIALS.exception();
        }

        keycloakAdminClient.unlock(user.id());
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
            final var users = search(request.username(), request.email());
            if (users.isEmpty() || !users.stream().allMatch(KeycloakUser::replaceable)) throw Error.USER_ALREADY_EXISTS.exception();
            users.forEach(user -> delete(user.id()));
            return create(request);
        }
    }

    public Optional<UserResponse> get(final UUID id) {
        return Optional
            .ofNullable(keycloakAdminClient.get(id))
            .filter(user -> user.id() != null)
            .map(user -> new UserResponse(user.id(), user.username(), user.email(), user.verified(), Boolean.TRUE.equals(user.enabled())));
    }

    public void verify(final UUID id) {
        keycloakAdminClient.update(id, KeycloakUser.builder().emailVerified(true).build());
    }

    public void updateEmail(final UUID id, final UpdateEmailRequest request) {
        keycloakAdminClient.searchByEmail(request.email()).stream().filter(user -> !id.equals(user.id())).filter(KeycloakUser::replaceable).forEach(user -> delete(user.id()));
        keycloakAdminClient.update(id, KeycloakUser.builder().email(request.email()).emailVerified(true).build());
        keycloakAdminClient.logout(id);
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

    public void updatePassword(final UpdatePasswordRequest request) {
        final var username = Optional.ofNullable(keycloakAdminClient.get(request.id())).map(KeycloakUser::username).orElseThrow(Error.INVALID_CREDENTIALS::exception);
        final var subject = jwtDecoder.decode(auth(new AuthRequest(username, request.currentPassword())).accessToken()).getSubject();
        if (!request.id().toString().equals(subject)) throw Error.INVALID_CREDENTIALS.exception();
        password(request.id(), request.newPassword());
    }

    @Transactional
    public UUID resetPassword(final ResetPasswordOtpRequest request) {
        return otp(PASSWORD_RESET, request.login());
    }

    public void resetPassword(final ResetPasswordRequest request) {
        final var user = verified(request.login()).orElseThrow(OtpError.INVALID_OTP::exception);
        otpService.validate(new ValidateOtpRequest(PASSWORD_RESET, key(request.otpId(), user), request.otp()));
        password(user.id(), request.newPassword());
        keycloakAdminClient.unlock(user.id());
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

    private UUID otp(final String type, final String login) {
        final var otpId = UUID.randomUUID();

        verified(login).ifPresent(user -> {
            final var otp = otpService.generate(new GenerateOtpRequest(type, key(otpId, user)));
            notificationService.otp(new OtpEmailRequest(user.email(), otp));
        });

        return otpId;
    }

    private String key(final UUID otpId, final KeycloakUser user) {
        return otpId + ":" + user.id() + ":" + user.email();
    }

    private Optional<KeycloakUser> verified(final String login) {
        return single(login)
            .filter(KeycloakUser::verified)
            .filter(user -> keycloakAdminClient.roles(user.id()).stream().map(KeycloakRole::name).noneMatch(ADMIN::equals));
    }

    private Optional<KeycloakUser> single(final String login) {
        final var users = search(login, login);
        return users.size() == 1 ? Optional.of(users.getFirst()) : Optional.empty();
    }

    private List<KeycloakUser> search(final String username, final String email) {
        return Stream.concat(keycloakAdminClient.searchByUsername(username).stream(), keycloakAdminClient.searchByEmail(email).stream()).distinct().toList();
    }

    private void password(final UUID id, final String password) {
        keycloakAdminClient.resetPassword(id, KeycloakCredential.password(password));
        keycloakAdminClient.logout(id);
    }
}
