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
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
        final String clientId;
        try {
            clientId = SignedJWT.parse(request.refreshToken()).getJWTClaimsSet().getStringClaim("azp");
        } catch (final ParseException _) {
            throw Error.INVALID_CREDENTIALS.exception();
        }

        final String clientSecret;
        if (keycloakProperties.clientId().equals(clientId)) {
            clientSecret = keycloakProperties.clientSecret();
        } else if (keycloakProperties.passwordlessClientId().equals(clientId)) {
            clientSecret = keycloakProperties.passwordlessClientSecret();
        } else {
            throw Error.INVALID_CREDENTIALS.exception();
        }

        return token("refresh_token", clientId, clientSecret, Map.of("refresh_token", request.refreshToken()));
    }

    public void logout(final UUID id) {
        keycloakAdminClient.logout(id);
    }

    public UUID save(final SaveUserRequest request) {
        try {
            return create(request);
        } catch (final HttpClientErrorException.Conflict _) {
            return update(request);
        }
    }

    public Optional<UserResponse> get(final UUID id) {
        return Optional.ofNullable(keycloakAdminClient.get(id)).filter(user -> user.id() != null).map(KeycloakService::response);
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
        verifyPassword(request.id(), request.currentPassword());
        keycloakAdminClient.resetPassword(request.id(), KeycloakCredential.password(request.newPassword()));
        keycloakAdminClient.logout(request.id());
    }

    public void resetPassword(final ResetPasswordOtpRequest request) {
        otp(PASSWORD_RESET, request.login());
    }

    public void resetPassword(final ResetPasswordRequest request) {
        otpService.validate(new ValidateOtpRequest(PASSWORD_RESET, request.login(), request.otp()));
        final var id = verified(request.login()).orElseThrow(Error.INVALID_CREDENTIALS::exception).id();
        keycloakAdminClient.resetPassword(id, KeycloakCredential.password(request.newPassword()));
        keycloakAdminClient.logout(id);
    }

    private UUID create(final SaveUserRequest request) {
        final var response = keycloakAdminClient.create(user(request));
        return UUID.fromString(StringUtils.getFilename(response.getHeaders().getLocation().getPath()));
    }

    private UUID update(final SaveUserRequest request) {
        final var users = search(request.username(), request.email());
        if (users.size() != 1 || verified(users.getFirst()) || Boolean.FALSE.equals(users.getFirst().enabled())) throw Error.USER_ALREADY_EXISTS.exception();
        final var id = users.getFirst().id();
        keycloakAdminClient.update(id, user(request));
        return id;
    }

    private void otp(final String type, final String login) {
        if (verified(login).isEmpty()) return;
        final var otp = otpService.generate(new GenerateOtpRequest(type, login));
    }

    private List<KeycloakUser> search(final String username, final String email) {
        return Stream.concat(keycloakAdminClient.searchByUsername(username).stream(), keycloakAdminClient.searchByEmail(email).stream()).distinct().toList();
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

    private static boolean verified(final KeycloakUser user) {
        return user.email() == null || user.emailVerified();
    }

    private Optional<KeycloakUser> verified(final String login) {
        final var users = search(login, login);
        return users.size() == 1 && Boolean.TRUE.equals(users.getFirst().emailVerified()) ? Optional.of(users.getFirst()) : Optional.empty();
    }

    private void verifyPassword(final UUID id, final String password) {
        final var username = Optional.ofNullable(keycloakAdminClient.get(id)).map(KeycloakUser::username).orElseThrow(Error.INVALID_CREDENTIALS::exception);
        final var token = auth(new AuthRequest(username, password));

        if (!Objects.equals(id.toString(), jwtDecoder.decode(token.accessToken()).getSubject())) {
            throw Error.INVALID_CREDENTIALS.exception();
        }
    }

    private static UserResponse response(final KeycloakUser user) {
        return new UserResponse(user.id(), user.username(), user.email(), Boolean.TRUE.equals(user.emailVerified()), Boolean.TRUE.equals(user.enabled()));
    }

    private static KeycloakUser user(final SaveUserRequest request) {
        return KeycloakUser
            .builder()
            .firstName(UUID.randomUUID().toString())
            .lastName(UUID.randomUUID().toString())
            .username(request.username())
            .email(request.email())
            .emailVerified(false)
            .credentials(List.of(KeycloakCredential.password(request.password())))
            .enabled(true)
            .build();
    }
}
