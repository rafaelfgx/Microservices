package com.company.authservice.auth;

import com.company.authservice.shared.Data;
import com.company.authservice.shared.IntegrationTest;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

class AuthIntegrationTest extends IntegrationTest {
    @Test
    void shouldReturnUnauthorizedWhenCredentialsAreInvalid() {
        Assertions.assertThat(auth(Data.AUTH_REQUEST_INVALID)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnUnauthorizedWhenValidCredentialsFollowTooManyFailedAttempts() {
        final var invalid = new AuthRequest(Data.AUTH_REQUEST_VALID.login(), "invalid");
        IntStream.range(0, 5).forEach(_ -> Assertions.assertThat(auth(invalid)).hasStatus(HttpStatus.UNAUTHORIZED));
        Assertions.assertThat(auth(Data.AUTH_REQUEST_VALID)).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnOkWhenCredentialsAreValid() {
        tokens(auth(Data.AUTH_REQUEST_VALID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin", "admin@mail.com"})
    void shouldAuthenticateWithLoginField(final String login) {
        Assertions.assertThat(post("/auth", Map.of("login", login, "password", Data.AUTH_REQUEST_VALID.password()))).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRejectAuthenticationWithoutLoginField() {
        Assertions.assertThat(post("/auth", Map.of("username", "admin", "password", Data.AUTH_REQUEST_VALID.password()))).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturnUnauthorizedWhenAuthorizationIsMissing() {
        Assertions.assertThat(mvc.get().uri("/auth").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldReturnOkWhenAuthorizationIsPresent() {
        Assertions.assertThat(mvc.get().uri("/auth").header("Authorization", authorization).exchange()).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldRevokeSessionsWhenLoggingOut() {
        final var refreshToken = tokens(auth(Data.AUTH_REQUEST_VALID)).refreshToken();
        Assertions.assertThat(mvc.post().uri("/auth/logout").header("Authorization", authorization).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(post("/auth/refresh", new RefreshRequest(refreshToken))).hasStatus(HttpStatus.UNAUTHORIZED);
        tokens(auth(Data.AUTH_REQUEST_VALID));
    }

    @Test
    void shouldRejectLogoutWithoutAuthorization() {
        Assertions.assertThat(mvc.post().uri("/auth/logout").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldRequireAdminOrSystemRoleForProtectedEndpoints() {
        Assertions.assertThat(mvc.get().uri("/outbox").exchange()).hasStatus(HttpStatus.UNAUTHORIZED);
        Assertions.assertThat(mvc.delete().uri("/outbox/{id}", UUID.randomUUID()).exchange()).hasStatus(HttpStatus.UNAUTHORIZED);

        for (final var authorized : new String[]{authorization, bearerToken("authservice")}) {
            Assertions.assertThat(mvc.get().uri("/outbox").header("Authorization", authorized).exchange()).hasStatus(HttpStatus.OK);
            Assertions.assertThat(mvc.delete().uri("/outbox/{id}", UUID.randomUUID()).header("Authorization", authorized).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"})
    void shouldAllowAnonymousAccessToHealth(final String uri) {
        Assertions.assertThat(mvc.get().uri(uri).exchange()).hasStatus(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/metrics", "/actuator/metrics/jvm.memory.used"})
    void shouldRequireAdminOrSystemRoleForMetrics(final String uri) {
        Assertions.assertThat(mvc.get().uri(uri).exchange()).hasStatus(HttpStatus.UNAUTHORIZED);

        for (final var authorized : new String[]{authorization, bearerToken("authservice")}) {
            Assertions.assertThat(mvc.get().uri(uri).header("Authorization", authorized).exchange()).hasStatus(HttpStatus.OK);
        }
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldRejectInvalidAuthenticationRequests(final AuthRequest request) {
        Assertions.assertThat(auth(request)).hasStatus(HttpStatus.BAD_REQUEST);
    }

    private static Stream<AuthRequest> invalidRequests() {
        return Stream.of(new AuthRequest(null, "password"), new AuthRequest("", "password"), new AuthRequest("username", null), new AuthRequest("username", ""));
    }
}
