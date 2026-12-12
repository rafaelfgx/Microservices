package com.company.authservice.shared;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.auth.PasswordlessOtpRequest;
import com.company.authservice.auth.PasswordlessRequest;
import com.company.authservice.keycloak.KeycloakCredential;
import com.company.authservice.keycloak.KeycloakProperties;
import com.company.authservice.keycloak.KeycloakUser;
import com.company.authservice.user.ResetPasswordOtpRequest;
import com.company.authservice.user.ResetPasswordRequest;
import com.company.authservice.user.SaveUserRequest;
import com.company.authservice.user.UpdatePasswordRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Data {
    public static final UUID ID = UUID.randomUUID();
    public static final String EMAIL = "email@mail.com";
    public static final String USERNAME = "username";
    public static final String PASSWORD = "P@$$w0rd10";
    public static final AuthRequest AUTH_REQUEST_VALID = new AuthRequest("admin", "P@$$w0rd");
    public static final AuthRequest USER_AUTH_REQUEST = new AuthRequest("user", "P@$$w0rd");
    public static final AuthRequest AUTH_REQUEST_INVALID = new AuthRequest("invalid", "invalid");
    public static final UUID OTP_ID = UUID.randomUUID();
    public static final String OTP = "1234567890";
    public static final String OTP_TYPE = "PASSWORDLESS_AUTH";
    public static final PasswordlessOtpRequest PASSWORDLESS_OTP_REQUEST = new PasswordlessOtpRequest(USER_AUTH_REQUEST.login());
    public static final PasswordlessRequest PASSWORDLESS_REQUEST = new PasswordlessRequest(USER_AUTH_REQUEST.login(), OTP_ID, OTP);
    public static final SaveUserRequest SAVE_USER_REQUEST = new SaveUserRequest(EMAIL, USERNAME, PASSWORD);
    public static final UpdatePasswordRequest UPDATE_PASSWORD_REQUEST = new UpdatePasswordRequest(ID, "current", "new");
    public static final String RESET_PASSWORD_OTP_TYPE = "PASSWORD_RESET";
    public static final ResetPasswordOtpRequest RESET_PASSWORD_OTP_REQUEST = new ResetPasswordOtpRequest(USER_AUTH_REQUEST.login());
    public static final ResetPasswordRequest RESET_PASSWORD_REQUEST = new ResetPasswordRequest(USER_AUTH_REQUEST.login(), OTP_ID, OTP, "new");
    public static final KeycloakProperties KEYCLOAK_PROPERTIES = new KeycloakProperties("client", "secret", "passwordless-client", "passwordless-secret");
    public static final KeycloakUser KEYCLOAK_USER = KeycloakUser
        .builder()
        .username(SAVE_USER_REQUEST.username())
        .email(SAVE_USER_REQUEST.email())
        .emailVerified(false)
        .credentials(List.of(KeycloakCredential.password(SAVE_USER_REQUEST.password())))
        .enabled(true)
        .build();
}
