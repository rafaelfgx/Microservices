package com.company.authservice.user;

import com.company.authservice.auth.AuthRequest;
import com.company.authservice.shared.Data;
import com.company.authservice.shared.IntegrationTest;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

class UserIntegrationTest extends IntegrationTest {
    private static final String SYSTEM_CLIENT = "system-client";

    private static final List<Map.Entry<HttpMethod, String>> USER_ENDPOINTS = List.of(
        Map.entry(HttpMethod.POST, "/users"),
        Map.entry(HttpMethod.GET, "/users/{id}"),
        Map.entry(HttpMethod.PATCH, "/users/{id}/verify"),
        Map.entry(HttpMethod.PATCH, "/users/{id}/email"),
        Map.entry(HttpMethod.PATCH, "/users/{id}/enable"),
        Map.entry(HttpMethod.PATCH, "/users/{id}/disable"),
        Map.entry(HttpMethod.POST, "/users/{id}/logout"),
        Map.entry(HttpMethod.DELETE, "/users/{id}")
    );

    @Test
    void shouldReturnUnauthorizedWhenManagingUsersWithoutAuthorization() {
        assertUserEndpoints(null, HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldManageUsersWhenRoleIsAdminOrSystem() {
        for (final var token : new String[]{authorization(), bearerToken(USERS_CLIENT)}) {
            final var userId = id(save(token, Data.SAVE_USER_REQUEST));
            Assertions.assertThat(verify(token, userId)).hasStatus(HttpStatus.NO_CONTENT);
            Assertions.assertThat(delete(token, userId)).hasStatus(HttpStatus.NO_CONTENT);
        }
    }

    @ParameterizedTest
    @MethodSource("requestsReusingUsernameOrEmail")
    void shouldReplaceUnverifiedUserWhenUsernameOrEmailIsReused(final SaveUserRequest request) {
        final var replaced = id(save(Data.SAVE_USER_REQUEST));
        final var id = id(save(request));
        Assertions.assertThat(id).isNotEqualTo(replaced);
        Assertions.assertThat(get(replaced)).hasStatus(HttpStatus.NOT_FOUND);
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(request)).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldNotVerifyReplacementWhenVerifyingReplacedUser() {
        final var replaced = id(save(Data.SAVE_USER_REQUEST));
        final var request = new SaveUserRequest(Data.EMAIL, Data.USERNAME, "N3wP@$$w0rd");
        final var id = id(save(request));
        Assertions.assertThat(verify(replaced)).hasStatus(HttpStatus.NOT_FOUND);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, false, true));
        Assertions.assertThat(auth(request)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReplaceUnverifiedUsersWhenUsernameAndEmailBelongToDifferentUsers() {
        id(save(Data.SAVE_USER_REQUEST));
        id(save(new SaveUserRequest("another@mail.com", "another", Data.PASSWORD)));
        Assertions.assertThat(save(new SaveUserRequest("another@mail.com", Data.USERNAME, Data.PASSWORD))).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @MethodSource("requestsReusingUsernameOrEmail")
    void shouldReturnConflictWhenUsernameOrEmailBelongsToVerifiedUser(final SaveUserRequest request) {
        Assertions.assertThat(verify(id(save(Data.SAVE_USER_REQUEST)))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(save(request)).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(request)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnConflictWhenSavingUserWithVerifiedEmail() {
        final var request = new SaveUserRequest("admin@mail.com", Data.AUTH_REQUEST_VALID.login(), "N3wP@$$w0rd");
        Assertions.assertThat(save(request)).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(request)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnConflictWhenUsernameBelongsToServiceAccount() {
        Assertions.assertThat(save(new SaveUserRequest(Data.EMAIL, "service-account-authservice", Data.PASSWORD))).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(save(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldAuthenticateOnlyWhenUserIsVerified() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldKeepUserVerifiedWhenEmailIsUpdated() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(updateEmail(id, "NEW@mail.com")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, "new@mail.com", true, true));
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnConflictWhenChangingEmailToEmailOfAnotherUser() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(verify(id(save(new SaveUserRequest("another@mail.com", "another", Data.PASSWORD))))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(updateEmail(id, "another@mail.com")).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, false, true));
    }

    @Test
    void shouldReplaceUnverifiedUserWhenChangingToItsEmail() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        final var replaced = id(save(new SaveUserRequest("another@mail.com", "another", Data.PASSWORD)));
        Assertions.assertThat(updateEmail(id, Data.EMAIL)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(updateEmail(id, "another@mail.com")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(get(replaced)).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldRevokeSessionsWhenEmailIsUpdated() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        final var refreshToken = tokens(auth(Data.SAVE_USER_REQUEST)).refreshToken();
        Assertions.assertThat(updateEmail(id, "new@mail.com")).hasStatus(HttpStatus.NO_CONTENT);
        assertRevoked(refreshToken);
    }

    @Test
    void shouldRejectEmailUpdateWhenRequestIsInvalid() {
        Assertions.assertThat(updateEmail(UUID.randomUUID(), "invalid")).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturnNotFoundWhenVerifyingUnknownUser() {
        Assertions.assertThat(verify(UUID.randomUUID())).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnNoContentWhenDeletingUser() {
        Assertions.assertThat(delete(UUID.randomUUID())).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(delete(id(save(Data.SAVE_USER_REQUEST)))).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void shouldReturnUserWhenUserExists() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, false, true));
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, true, true));
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() {
        Assertions.assertThat(get(UUID.randomUUID())).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldRejectAuthenticationWhenUserIsDisabled() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        final var refreshToken = tokens(auth(Data.SAVE_USER_REQUEST)).refreshToken();
        Assertions.assertThat(transition(id, "disable")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, true, false));
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
        assertRevoked(refreshToken);
        Assertions.assertThat(transition(id, "enable")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnConflictWhenReusingUsernameOrEmailOfDisabledUnverifiedUser() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(transition(id, "disable")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(save(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.CONFLICT);
        Assertions.assertThat(get(id)).hasStatus(HttpStatus.OK).bodyJson().convertTo(UserResponse.class).isEqualTo(new UserResponse(id, Data.USERNAME, Data.EMAIL, false, false));
        Assertions.assertThat(transition(id, "enable")).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(id(save(Data.SAVE_USER_REQUEST))).isNotEqualTo(id);
    }

    @Test
    void shouldRevokeSessionsWhenUserIsLoggedOut() {
        final var id = id(save(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(verify(id)).hasStatus(HttpStatus.NO_CONTENT);
        final var refreshToken = tokens(auth(Data.SAVE_USER_REQUEST)).refreshToken();
        Assertions.assertThat(logout(id)).hasStatus(HttpStatus.NO_CONTENT);
        assertRevoked(refreshToken);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnNotFoundWhenChangingStateOfUnknownUser() {
        Assertions.assertThat(transition(UUID.randomUUID(), "enable")).hasStatus(HttpStatus.NOT_FOUND);
        Assertions.assertThat(transition(UUID.randomUUID(), "disable")).hasStatus(HttpStatus.NOT_FOUND);
        Assertions.assertThat(logout(UUID.randomUUID())).hasStatus(HttpStatus.NO_CONTENT);
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldReturnBadRequestWhenUserRequestIsInvalid(final SaveUserRequest request) {
        Assertions.assertThat(save(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldUpdatePasswordWhenCurrentPasswordIsCorrect() {
        final var request = new UpdatePasswordRequest(null, Data.AUTH_REQUEST_VALID.password(), "N3wP@$$w0rd");
        Assertions.assertThat(updatePassword(request)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(new AuthRequest(Data.AUTH_REQUEST_VALID.login(), "N3wP@$$w0rd"))).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRevokeSessionsWhenPasswordIsUpdated() {
        final var refreshToken = tokens(auth(Data.AUTH_REQUEST_VALID)).refreshToken();
        Assertions.assertThat(updatePassword(new UpdatePasswordRequest(null, Data.AUTH_REQUEST_VALID.password(), "N3wP@$$w0rd"))).hasStatus(HttpStatus.NO_CONTENT);
        assertRevoked(refreshToken);
    }

    @Test
    void shouldReturnUnauthorizedAndKeepPasswordWhenCurrentPasswordIsIncorrect() {
        Assertions.assertThat(updatePassword(new UpdatePasswordRequest(null, "incorrect", "N3wP@$$w0rd"))).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnForbiddenWhenUserHasNoAdminOrSystemRole() {
        assertUserEndpoints(verifiedUserToken(), HttpStatus.FORBIDDEN);
    }

    @ParameterizedTest
    @ValueSource(strings = {"authservice", SYSTEM_CLIENT})
    void shouldReturnForbiddenWhenSystemClientHasNoUsersRole(final String client) {
        assertUserEndpoints(bearerToken(client), HttpStatus.FORBIDDEN);
    }

    @Test
    void shouldReturnOwnTokenWhenUserHasNoAdminOrSystemRole() {
        assertUsername(verifiedUserToken(), Data.USERNAME);
    }

    @Test
    void shouldLogoutWhenUserHasNoAdminOrSystemRole() {
        Assertions.assertThat(verify(id(save(Data.SAVE_USER_REQUEST)))).hasStatus(HttpStatus.NO_CONTENT);
        final var tokens = tokens(auth(Data.SAVE_USER_REQUEST));
        Assertions.assertThat(mvc.post().uri("/auth/logout").header("Authorization", "Bearer " + tokens.accessToken()).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        assertRevoked(tokens.refreshToken());
    }

    @Test
    void shouldUpdatePasswordWhenUserHasNoAdminOrSystemRole() {
        final var token = verifiedUserToken();
        Assertions.assertThat(updatePassword(token, new UpdatePasswordRequest(null, Data.PASSWORD, "N3wP@$$w0rd"))).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(auth(new AuthRequest(Data.USERNAME, "N3wP@$$w0rd"))).hasStatus(HttpStatus.OK);
        Assertions.assertThat(auth(Data.SAVE_USER_REQUEST)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenUpdatingPasswordWithoutAuthorization() {
        Assertions.assertThat(patch("/users/update/password", new UpdatePasswordRequest(null, Data.PASSWORD, "N3wP@$$w0rd"))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenChangingPasswordOfDeletedUser() {
        final var id = UUID.fromString(Assertions.assertThat(mvc.get().uri("/auth").header("Authorization", authorization()).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.claims.sub").asString().actual());
        Assertions.assertThat(delete(id)).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(updatePassword(new UpdatePasswordRequest(null, Data.AUTH_REQUEST_VALID.password(), "N3wP@$$w0rd"))).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    private static Stream<SaveUserRequest> requestsReusingUsernameOrEmail() {
        return Stream.of(new SaveUserRequest(Data.EMAIL, Data.USERNAME, "N3wP@$$w0rd"), new SaveUserRequest("another@mail.com", Data.USERNAME, "N3wP@$$w0rd"), new SaveUserRequest(Data.EMAIL, "another", "N3wP@$$w0rd"), new SaveUserRequest("EMAIL@MAIL.COM", "USERNAME", "N3wP@$$w0rd"));
    }

    private static Stream<SaveUserRequest> invalidRequests() {
        return Stream.of(new SaveUserRequest(null, Data.USERNAME, Data.PASSWORD), new SaveUserRequest("", Data.USERNAME, Data.PASSWORD), new SaveUserRequest("invalid", Data.USERNAME, Data.PASSWORD), new SaveUserRequest(Data.EMAIL, null, Data.PASSWORD), new SaveUserRequest(Data.EMAIL, "", Data.PASSWORD), new SaveUserRequest(Data.EMAIL, "admin@mail.com", Data.PASSWORD), new SaveUserRequest(Data.EMAIL, Data.USERNAME, null), new SaveUserRequest(Data.EMAIL, Data.USERNAME, ""));
    }

    private MvcTestResult auth(final SaveUserRequest request) {
        return auth(new AuthRequest(request.username(), request.password()));
    }

    private MvcTestResult verify(final UUID id) {
        return verify(bearerToken(USERS_CLIENT), id);
    }

    private MvcTestResult verify(final String token, final UUID id) {
        return mvc.patch().uri("/users/{id}/verify", id).header("Authorization", token).exchange();
    }

    private MvcTestResult updateEmail(final UUID id, final String email) {
        return mvc.patch().uri("/users/{id}/email", id).header("Authorization", bearerToken(USERS_CLIENT)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email", email))).exchange();
    }

    private MvcTestResult delete(final UUID id) {
        return delete(bearerToken(USERS_CLIENT), id);
    }

    private MvcTestResult delete(final String token, final UUID id) {
        return mvc.delete().uri("/users/{id}", id).header("Authorization", token).exchange();
    }

    private MvcTestResult get(final UUID id) {
        return mvc.get().uri("/users/{id}", id).header("Authorization", bearerToken(USERS_CLIENT)).exchange();
    }

    private MvcTestResult transition(final UUID id, final String transition) {
        return mvc.patch().uri("/users/{id}/{transition}", id, transition).header("Authorization", bearerToken(USERS_CLIENT)).exchange();
    }

    private MvcTestResult logout(final UUID id) {
        return mvc.post().uri("/users/{id}/logout", id).header("Authorization", bearerToken(USERS_CLIENT)).exchange();
    }

    private MvcTestResult updatePassword(final UpdatePasswordRequest request) {
        return updatePassword(authorization(), request);
    }

    private MvcTestResult updatePassword(final String token, final UpdatePasswordRequest request) {
        return mvc.patch().uri("/users/update/password").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)).exchange();
    }

    private String verifiedUserToken() {
        Assertions.assertThat(verify(id(save(Data.SAVE_USER_REQUEST)))).hasStatus(HttpStatus.NO_CONTENT);
        return "Bearer " + tokens(auth(Data.SAVE_USER_REQUEST)).accessToken();
    }

    private void assertUserEndpoints(final String token, final HttpStatus status) {
        USER_ENDPOINTS.forEach(endpoint -> {
            final var request = mvc.method(endpoint.getKey()).uri(endpoint.getValue(), UUID.randomUUID());
            if (token != null) {
                request.header("Authorization", token);
            }
            Assertions.assertThat(request.exchange()).hasStatus(status);
        });
    }
}
