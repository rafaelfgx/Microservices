package com.company.authservice.keycloak;

import com.company.authservice.auth.AuthResponse;
import com.company.authservice.auth.RefreshRequest;
import com.company.authservice.shared.Data;
import com.company.authservice.shared.Error;
import com.company.authservice.user.UserResponse;
import com.company.starter.exception.ApplicationError;
import com.company.starter.exception.ApplicationException;
import com.company.starter.notification.NotificationService;
import com.company.starter.notification.OtpEmailRequest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpError;
import com.company.starter.otp.OtpService;
import com.company.starter.otp.ValidateOtpRequest;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.util.MultiValueMap;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.client.HttpClientErrorException;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

class KeycloakServiceTest {
    private static final KeycloakToken KEYCLOAK_TOKEN = new KeycloakToken("access", 300L, "refresh", 1800L);
    private static final AuthResponse AUTH_RESPONSE = new AuthResponse("access", 300L, "refresh", 1800L);
    private static final KeycloakUser ADMIN = user("admin@mail.com", true);
    private final JwtDecoder jwtDecoder = Mockito.mock();
    private final KeycloakAdminClient keycloakAdminClient = Mockito.mock();
    private final KeycloakTokenClient keycloakTokenClient = Mockito.mock();
    private final OtpService otpService = Mockito.mock();
    private final NotificationService notificationService = Mockito.mock();
    private final KeycloakService keycloakService = new KeycloakService(keycloakAdminClient, keycloakTokenClient, Data.KEYCLOAK_PROPERTIES, jwtDecoder, otpService, notificationService);

    @Test
    void shouldReturnTokensWhenCredentialsAreValid() {
        final var form = MultiValueMap.fromSingleValue(Map.of(
            "grant_type", "password",
            "client_id", Data.KEYCLOAK_PROPERTIES.clientId(),
            "client_secret", Data.KEYCLOAK_PROPERTIES.clientSecret(),
            "username", Data.AUTH_REQUEST_VALID.login(),
            "password", Data.AUTH_REQUEST_VALID.password()
        ));
        Mockito.when(keycloakTokenClient.token(form)).thenReturn(KEYCLOAK_TOKEN);
        Assertions.assertThat(keycloakService.auth(Data.AUTH_REQUEST_VALID)).isEqualTo(AUTH_RESPONSE);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "BAD_REQUEST"})
    void shouldThrowInvalidCredentialsWhenTokenIsRejected(final HttpStatus status) {
        rejectToken(status);
        assertErrorResponse(() -> keycloakService.auth(Data.AUTH_REQUEST_INVALID), Error.INVALID_CREDENTIALS);
    }

    @Test
    void shouldPropagateWhenTokenEndpointFailsUnexpectedly() {
        Mockito.when(keycloakTokenClient.token(Mockito.any())).thenThrow(HttpClientErrorException.Forbidden.class);
        Assertions
            .assertThatThrownBy(() -> keycloakService.auth(Data.AUTH_REQUEST_VALID))
            .isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true"})
    void shouldGeneratePasswordlessOtpWhenLoginBelongsToVerifiedUser(final boolean matchesUsername, final boolean matchesEmail) {
        final var owner = user("admin@mail.com", true);
        search(matchesUsername ? List.of(owner) : List.of(), matchesEmail ? List.of(owner) : List.of());
        Mockito.when(otpService.generate(Mockito.any())).thenReturn(Data.OTP);
        final var otpId = keycloakService.passwordless(Data.PASSWORDLESS_OTP_REQUEST);
        Mockito.verify(otpService).generate(new GenerateOtpRequest(Data.OTP_TYPE, otpId + ":" + owner.id() + ":" + owner.email()));
        Mockito.verify(notificationService).otp(new OtpEmailRequest(owner.email(), Data.OTP));
    }

    @ParameterizedTest
    @MethodSource("usersNotAllowedToAuthenticateWithoutPassword")
    void shouldNotGeneratePasswordlessOtpWhenUserIsNotAllowed(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        search(usernameOwners, emailOwners);
        Assertions.assertThat(keycloakService.passwordless(Data.PASSWORDLESS_OTP_REQUEST)).isNotNull();
        Mockito.verifyNoInteractions(otpService);
    }

    @Test
    void shouldPropagateWhenPasswordlessUserSearchFails() {
        Mockito.when(keycloakAdminClient.searchByUsername(Data.PASSWORDLESS_OTP_REQUEST.login())).thenThrow(HttpClientErrorException.Forbidden.class);
        Assertions.assertThatThrownBy(() -> keycloakService.passwordless(Data.PASSWORDLESS_OTP_REQUEST)).isInstanceOf(HttpClientErrorException.Forbidden.class);
        Mockito.verifyNoInteractions(otpService);
    }

    @Test
    void shouldReturnTokensWhenPasswordlessOtpIsValid() {
        final var owner = user("admin@mail.com", true);
        search(List.of(owner), List.of());
        final var form = MultiValueMap.fromSingleValue(Map.of(
            "grant_type", "password",
            "client_id", Data.KEYCLOAK_PROPERTIES.passwordlessClientId(),
            "client_secret", Data.KEYCLOAK_PROPERTIES.passwordlessClientSecret(),
            "username", Data.PASSWORDLESS_REQUEST.login()
        ));
        Mockito.when(keycloakTokenClient.token(form)).thenReturn(KEYCLOAK_TOKEN);
        Assertions.assertThat(keycloakService.passwordless(Data.PASSWORDLESS_REQUEST)).isEqualTo(AUTH_RESPONSE);
        Mockito.verify(otpService).validate(new ValidateOtpRequest(Data.OTP_TYPE, Data.OTP_ID + ":" + owner.id() + ":" + owner.email(), Data.OTP));
    }

    @Test
    void shouldRejectInvalidPasswordlessOtpWithoutRequestingToken() {
        search(List.of(user("admin@mail.com", true)), List.of());
        Mockito.doThrow(OtpError.INVALID_OTP.exception()).when(otpService).validate(Mockito.any());
        assertErrorResponse(() -> keycloakService.passwordless(Data.PASSWORDLESS_REQUEST), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
    }

    @ParameterizedTest
    @MethodSource("usersNotAllowedToAuthenticateWithoutPassword")
    void shouldNotRequestPasswordlessTokenWhenUserIsNotAllowed(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        search(usernameOwners, emailOwners);
        assertErrorResponse(() -> keycloakService.passwordless(Data.PASSWORDLESS_REQUEST), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "BAD_REQUEST"})
    void shouldThrowInvalidCredentialsWhenPasswordlessTokenIsRejected(final HttpStatus status) {
        search(List.of(user("admin@mail.com", true)), List.of());
        rejectToken(status);
        assertErrorResponse(() -> keycloakService.passwordless(Data.PASSWORDLESS_REQUEST), Error.INVALID_CREDENTIALS);
    }

    @ParameterizedTest
    @CsvSource({"client,secret", "passwordless-client,passwordless-secret"})
    void shouldRefreshTokensUsingTheIssuingClient(final String clientId, final String clientSecret) throws Exception {
        final var refreshToken = refreshToken(clientId);
        final var form = MultiValueMap.fromSingleValue(Map.of(
            "grant_type", "refresh_token",
            "client_id", clientId,
            "client_secret", clientSecret,
            "refresh_token", refreshToken
        ));
        Mockito.when(keycloakTokenClient.token(form)).thenReturn(KEYCLOAK_TOKEN);
        Assertions.assertThat(keycloakService.refresh(new RefreshRequest(refreshToken))).isEqualTo(AUTH_RESPONSE);
    }

    @Test
    void shouldRejectMalformedRefreshTokenWithoutCallingKeycloak() {
        assertErrorResponse(() -> keycloakService.refresh(new RefreshRequest("invalid")), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
    }

    @Test
    void shouldRejectRefreshTokenWithUnknownClientWithoutCallingKeycloak() throws Exception {
        assertErrorResponse(() -> keycloakService.refresh(new RefreshRequest(refreshToken("other-client"))), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
    }

    @Test
    void shouldRejectRefreshTokenWithMissingClientWithoutCallingKeycloak() throws Exception {
        assertErrorResponse(() -> keycloakService.refresh(new RefreshRequest(refreshToken(null))), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "BAD_REQUEST"})
    void shouldRejectRefreshTokenWhenKeycloakRejectsIt(final HttpStatus status) throws Exception {
        rejectToken(status);
        assertErrorResponse(() -> keycloakService.refresh(new RefreshRequest(refreshToken("client"))), Error.INVALID_CREDENTIALS);
    }

    @Test
    void shouldPropagateUnexpectedRefreshFailure() throws Exception {
        Mockito.when(keycloakTokenClient.token(Mockito.any())).thenThrow(HttpClientErrorException.Forbidden.class);
        Assertions.assertThatThrownBy(() -> keycloakService.refresh(new RefreshRequest(refreshToken("client")))).isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void shouldDelegateLogout() {
        keycloakService.logout(Data.ID);
        Mockito.verify(keycloakAdminClient).logout(Data.ID);
    }

    @Test
    void shouldReturnIdWhenUserIsCreated() {
        final var location = URI.create("http://localhost/admin/realms/realm/users/" + Data.ID);
        Mockito.when(keycloakAdminClient.create(keycloakUser())).thenReturn(ResponseEntity.created(location).build());
        Assertions.assertThat(keycloakService.save(Data.SAVE_USER_REQUEST)).isEqualTo(Data.ID);
        Mockito.verify(keycloakAdminClient, Mockito.never()).delete(Mockito.any());
    }

    @ParameterizedTest
    @CsvSource({"true,true", "true,false", "false,true"})
    void shouldReplaceUnverifiedUserMatchingUsernameOrEmail(final boolean matchesUsername, final boolean matchesEmail) {
        final var owner = user(Data.SAVE_USER_REQUEST.email(), false);
        conflict(matchesUsername ? List.of(owner) : List.of(), matchesEmail ? List.of(owner) : List.of());
        Assertions.assertThat(keycloakService.save(Data.SAVE_USER_REQUEST)).isEqualTo(Data.ID);
        final var order = Mockito.inOrder(keycloakAdminClient);
        order.verify(keycloakAdminClient).delete(owner.id());
        order.verify(keycloakAdminClient).create(keycloakUser());
        Mockito.verify(keycloakAdminClient, Mockito.never()).update(Mockito.any(), Mockito.any());
    }

    @Test
    void shouldThrowConflictWhenUserIsVerified() {
        conflict(List.of(user(Data.SAVE_USER_REQUEST.email(), true)), List.of());
        assertConflict();
    }

    @Test
    void shouldThrowConflictWhenUserIsDisabled() {
        conflict(List.of(KeycloakUser.builder().id(UUID.randomUUID()).email(Data.SAVE_USER_REQUEST.email()).emailVerified(false).enabled(false).build()), List.of());
        assertConflict();
    }

    @Test
    void shouldThrowConflictWhenUserHasNoEmail() {
        conflict(List.of(user(null, false)), List.of());
        assertConflict();
    }

    @Test
    void shouldThrowConflictWhenAnyMatchingUserIsVerified() {
        conflict(List.of(user("another@mail.com", true)), List.of(user(Data.SAVE_USER_REQUEST.email(), false)));
        assertConflict();
    }

    @Test
    void shouldThrowConflictWhenNoUserMatchesUsernameOrEmail() {
        conflict(List.of(), List.of());
        assertConflict();
    }

    @Test
    void shouldPropagateWhenUserCreationFailsUnexpectedly() {
        Mockito.when(keycloakAdminClient.create(keycloakUser())).thenThrow(HttpClientErrorException.BadRequest.class);
        Assertions.assertThatThrownBy(() -> keycloakService.save(Data.SAVE_USER_REQUEST)).isInstanceOf(HttpClientErrorException.BadRequest.class);
        Mockito.verify(keycloakAdminClient, Mockito.never()).searchByUsername(Mockito.anyString());
    }

    @Test
    void shouldPropagateWhenUserSearchFails() {
        Mockito.when(keycloakAdminClient.create(keycloakUser())).thenThrow(HttpClientErrorException.Conflict.class);
        Mockito.when(keycloakAdminClient.searchByUsername(Data.SAVE_USER_REQUEST.username())).thenThrow(HttpClientErrorException.Forbidden.class);
        Assertions.assertThatThrownBy(() -> keycloakService.save(Data.SAVE_USER_REQUEST)).isInstanceOf(HttpClientErrorException.Forbidden.class);
        Mockito.verify(keycloakAdminClient, Mockito.never()).delete(Mockito.any());
    }

    @Test
    void shouldPropagateWhenUnverifiedUserDeletionFails() {
        final var owner = user(Data.SAVE_USER_REQUEST.email(), false);
        conflict(List.of(owner), List.of());
        Mockito.doThrow(HttpClientErrorException.Forbidden.class).when(keycloakAdminClient).delete(owner.id());
        Assertions.assertThatThrownBy(() -> keycloakService.save(Data.SAVE_USER_REQUEST)).isInstanceOf(HttpClientErrorException.Forbidden.class);
        Mockito.verify(keycloakAdminClient).create(keycloakUser());
    }

    @Test
    void shouldPropagateConflictWhenAnotherUserIsCreatedBeforeReplacement() {
        final var owner = user(Data.SAVE_USER_REQUEST.email(), false);
        conflict(List.of(owner), List.of());
        Mockito.doThrow(HttpClientErrorException.Conflict.class).when(keycloakAdminClient).create(keycloakUser());
        Assertions.assertThatThrownBy(() -> keycloakService.save(Data.SAVE_USER_REQUEST)).isInstanceOf(HttpClientErrorException.Conflict.class);
        Mockito.verify(keycloakAdminClient).delete(owner.id());
    }

    @Test
    void shouldMarkEmailAsVerifiedWhenUserIsVerified() {
        keycloakService.verify(Data.ID);
        Mockito.verify(keycloakAdminClient).update(Data.ID, KeycloakUser.builder().emailVerified(true).build());
    }

    @Test
    void shouldPropagateWhenUserVerificationFails() {
        Mockito.doThrow(HttpClientErrorException.Forbidden.class).when(keycloakAdminClient).update(Mockito.eq(Data.ID), Mockito.any());
        Assertions.assertThatThrownBy(() -> keycloakService.verify(Data.ID)).isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void shouldReturnUserWhenUserExists() {
        final var user = KeycloakUser.builder().id(Data.ID).username(Data.USERNAME).email(Data.EMAIL).emailVerified(true).enabled(true).build();
        Mockito.when(keycloakAdminClient.get(Data.ID)).thenReturn(user, KeycloakUser.builder().id(Data.ID).username(Data.USERNAME).build());
        Assertions.assertThat(keycloakService.get(Data.ID)).contains(new UserResponse(Data.ID, Data.USERNAME, Data.EMAIL, true, true));
        Assertions.assertThat(keycloakService.get(Data.ID)).contains(new UserResponse(Data.ID, Data.USERNAME, null, false, false));
    }

    @Test
    void shouldReturnEmptyWhenUserDoesNotExist() {
        Mockito.when(keycloakAdminClient.get(Data.ID)).thenReturn(null, KeycloakUser.builder().build());
        Assertions.assertThat(keycloakService.get(Data.ID)).isEmpty();
        Assertions.assertThat(keycloakService.get(Data.ID)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldUpdateOnlyEnabledWhenUserIsEnabledOrDisabled(final boolean enabled) {
        if (enabled) keycloakService.enable(Data.ID);
        else keycloakService.disable(Data.ID);
        Mockito.verify(keycloakAdminClient).update(Data.ID, KeycloakUser.builder().enabled(enabled).build());
    }

    @Test
    void shouldDelegateDelete() {
        keycloakService.delete(Data.ID);
        Mockito.verify(keycloakAdminClient).delete(Data.ID);
    }

    @Test
    void shouldPropagateWhenUserDeletionFails() {
        Mockito.doThrow(HttpClientErrorException.Forbidden.class).when(keycloakAdminClient).delete(Data.ID);
        Assertions.assertThatThrownBy(() -> keycloakService.delete(Data.ID)).isInstanceOf(HttpClientErrorException.Forbidden.class);
    }

    @Test
    void shouldUpdatePasswordAfterVerifyingCurrentPassword() {
        authenticate(Data.ID.toString());
        keycloakService.updatePassword(Data.UPDATE_PASSWORD_REQUEST);
        Mockito.verify(keycloakAdminClient).resetPassword(Data.ID, KeycloakCredential.password(Data.UPDATE_PASSWORD_REQUEST.newPassword()));
        Mockito.verify(keycloakAdminClient).logout(Data.ID);
    }

    @Test
    void shouldRejectPasswordWhenAuthenticatedTokenBelongsToAnotherUser() {
        authenticate("another-user");
        assertErrorResponse(() -> keycloakService.updatePassword(Data.UPDATE_PASSWORD_REQUEST), Error.INVALID_CREDENTIALS);
        Mockito.verify(keycloakAdminClient, Mockito.never()).resetPassword(Mockito.any(), Mockito.any());
        Mockito.verify(keycloakAdminClient, Mockito.never()).logout(Mockito.any());
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"UNAUTHORIZED", "BAD_REQUEST"})
    void shouldRejectPasswordUpdateWhenCurrentPasswordIsRejected(final HttpStatus status) {
        Mockito.when(keycloakAdminClient.get(Data.ID)).thenReturn(KeycloakUser.builder().username("username").build());
        rejectToken(status);
        assertErrorResponse(() -> keycloakService.updatePassword(Data.UPDATE_PASSWORD_REQUEST), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(jwtDecoder);
        Mockito.verify(keycloakAdminClient, Mockito.never()).resetPassword(Mockito.any(), Mockito.any());
        Mockito.verify(keycloakAdminClient, Mockito.never()).logout(Mockito.any());
    }

    @Test
    void shouldRejectPasswordUpdateWhenUserNoLongerExists() {
        Mockito.when(keycloakAdminClient.get(Data.ID)).thenReturn(null, KeycloakUser.builder().build());
        assertErrorResponse(() -> keycloakService.updatePassword(Data.UPDATE_PASSWORD_REQUEST), Error.INVALID_CREDENTIALS);
        assertErrorResponse(() -> keycloakService.updatePassword(Data.UPDATE_PASSWORD_REQUEST), Error.INVALID_CREDENTIALS);
        Mockito.verifyNoInteractions(keycloakTokenClient);
        Mockito.verify(keycloakAdminClient, Mockito.never()).resetPassword(Mockito.any(), Mockito.any());
    }

    @Test
    void shouldGenerateResetPasswordOtpWhenLoginBelongsToVerifiedUser() {
        final var owner = user("admin@mail.com", true);
        search(List.of(owner), List.of());
        Mockito.when(otpService.generate(Mockito.any())).thenReturn(Data.OTP);
        final var otpId = keycloakService.resetPassword(Data.RESET_PASSWORD_OTP_REQUEST);
        Mockito.verify(otpService).generate(new GenerateOtpRequest(Data.RESET_PASSWORD_OTP_TYPE, otpId + ":" + owner.id() + ":" + owner.email()));
        Mockito.verify(notificationService).otp(new OtpEmailRequest(owner.email(), Data.OTP));
    }

    @ParameterizedTest
    @MethodSource("usersNotAllowedToAuthenticateWithoutPassword")
    void shouldNotGenerateResetPasswordOtpWhenUserIsNotAllowed(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        search(usernameOwners, emailOwners);
        Assertions.assertThat(keycloakService.resetPassword(Data.RESET_PASSWORD_OTP_REQUEST)).isNotNull();
        Mockito.verifyNoInteractions(otpService);
    }

    @Test
    void shouldResetPasswordAndLogoutWhenOtpIsValid() {
        final var owner = user("admin@mail.com", true);
        search(List.of(owner), List.of(owner));
        keycloakService.resetPassword(Data.RESET_PASSWORD_REQUEST);
        final var order = Mockito.inOrder(otpService, keycloakAdminClient);
        order.verify(otpService).validate(new ValidateOtpRequest(Data.RESET_PASSWORD_OTP_TYPE, Data.OTP_ID + ":" + owner.id() + ":" + owner.email(), Data.OTP));
        order.verify(keycloakAdminClient).resetPassword(owner.id(), KeycloakCredential.password(Data.RESET_PASSWORD_REQUEST.newPassword()));
        order.verify(keycloakAdminClient).logout(owner.id());
    }

    @Test
    void shouldNotResetPasswordWhenOtpIsInvalid() {
        search(List.of(user("admin@mail.com", true)), List.of());
        Mockito.doThrow(OtpError.INVALID_OTP.exception()).when(otpService).validate(Mockito.any());
        Assertions.assertThatThrownBy(() -> keycloakService.resetPassword(Data.RESET_PASSWORD_REQUEST)).isInstanceOf(ApplicationException.class);
        Mockito.verify(keycloakAdminClient, Mockito.never()).resetPassword(Mockito.any(), Mockito.any());
    }

    @ParameterizedTest
    @MethodSource("usersNotAllowedToAuthenticateWithoutPassword")
    void shouldNotResetPasswordWhenUserIsNotAllowed(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        search(usernameOwners, emailOwners);
        assertErrorResponse(() -> keycloakService.resetPassword(Data.RESET_PASSWORD_REQUEST), OtpError.INVALID_OTP);
        Mockito.verify(keycloakAdminClient, Mockito.never()).resetPassword(Mockito.any(), Mockito.any());
        Mockito.verify(keycloakAdminClient, Mockito.never()).logout(Mockito.any());
    }

    private void rejectToken(final HttpStatus status) {
        Mockito.when(keycloakTokenClient.token(Mockito.any())).thenThrow(HttpClientErrorException.create(status, status.getReasonPhrase(), null, null, null));
    }

    private void authenticate(final String subject) {
        Mockito.when(keycloakAdminClient.get(Data.ID)).thenReturn(KeycloakUser.builder().username("username").build());
        Mockito.when(keycloakTokenClient.token(Mockito.any())).thenReturn(KEYCLOAK_TOKEN);
        Mockito.when(jwtDecoder.decode("access")).thenReturn(Jwt.withTokenValue("access").header("alg", "none").subject(subject).build());
    }

    private static String refreshToken(final String clientId) throws Exception {
        final var claims = new JWTClaimsSet.Builder();
        if (clientId != null) claims.claim("azp", clientId);
        final var token = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims.build());
        token.sign(new MACSigner(new byte[32]));
        return token.serialize();
    }

    private void conflict(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        final var location = URI.create("http://localhost/admin/realms/realm/users/" + Data.ID);
        Mockito.when(keycloakAdminClient.create(keycloakUser())).thenThrow(HttpClientErrorException.Conflict.class).thenReturn(ResponseEntity.created(location).build());
        Mockito.when(keycloakAdminClient.searchByUsername(Data.SAVE_USER_REQUEST.username())).thenReturn(usernameOwners);
        Mockito.when(keycloakAdminClient.searchByEmail(Data.SAVE_USER_REQUEST.email())).thenReturn(emailOwners);
    }

    private void search(final List<KeycloakUser> usernameOwners, final List<KeycloakUser> emailOwners) {
        Mockito.when(keycloakAdminClient.roles(ADMIN.id())).thenReturn(List.of(new KeycloakRole("default"), new KeycloakRole("admin")));
        Mockito.when(keycloakAdminClient.searchByUsername(Data.PASSWORDLESS_OTP_REQUEST.login())).thenReturn(usernameOwners);
        Mockito.when(keycloakAdminClient.searchByEmail(Data.PASSWORDLESS_OTP_REQUEST.login())).thenReturn(emailOwners);
    }

    private static Stream<Arguments> usersNotAllowedToAuthenticateWithoutPassword() {
        return Stream.of(
            Arguments.of(List.of(), List.of()),
            Arguments.of(List.of(user("admin@mail.com", false)), List.of()),
            Arguments.of(List.of(KeycloakUser.builder().id(UUID.randomUUID()).build()), List.of()),
            Arguments.of(List.of(ADMIN), List.of()),
            Arguments.of(List.of(user("admin@mail.com", true)), List.of(user("another@mail.com", true)))
        );
    }

    private void assertConflict() {
        assertErrorResponse(() -> keycloakService.save(Data.SAVE_USER_REQUEST), Error.USER_ALREADY_EXISTS);
        Mockito.verify(keycloakAdminClient, Mockito.never()).delete(Mockito.any());
    }

    private static KeycloakUser user(final String email, final boolean emailVerified) {
        return KeycloakUser.builder().id(UUID.randomUUID()).email(email).emailVerified(emailVerified).build();
    }

    private static KeycloakUser keycloakUser() {
        return Mockito.refEq(Data.KEYCLOAK_USER, "firstName", "lastName");
    }

    private static void assertErrorResponse(final ThrowingCallable callable, final ApplicationError error) {
        Assertions
            .assertThatThrownBy(callable)
            .isInstanceOfSatisfying(ErrorResponseException.class, exception -> {
                Assertions.assertThat(exception.getStatusCode()).isEqualTo(error.getStatus());
                Assertions.assertThat(exception.getBody().getDetail()).isEqualTo(error.getMessage());
            });
    }
}
