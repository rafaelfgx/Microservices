package com.company.starter.filters;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

class SubjectFilterTest {
    private final SubjectFilter subjectFilter = new SubjectFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        MDC.remove("subject.id");
        MDC.remove("subject.name");
    }

    @Test
    void shouldPutUserInMdcWhenAuthenticated() throws ServletException, IOException {
        final var id = UUID.randomUUID().toString();
        assertSubject(new JwtAuthenticationToken(jwt(Map.of("sub", id, "preferred_username", "name"))), id, "name");
    }

    @Test
    void shouldPutAnonymousWhenNoAuthenticationExists() throws ServletException, IOException {
        assertSubject(null, "anonymous", "anonymous");
    }

    @Test
    void shouldPutClientInMdcWhenJwtHasClientOnlyClaims() throws ServletException, IOException {
        assertSubject(new JwtAuthenticationToken(jwt(Map.of("sub", "sub", "client_id", "id", "client_name", "name"))), "sub", "name");
    }

    @Test
    void shouldPreferUserNameWhenJwtHasUserAndClientClaims() throws ServletException, IOException {
        assertSubject(new JwtAuthenticationToken(jwt(Map.of("sub", "sub", "preferred_username", "Name", "client_id", "id", "client_name", "name"))), "sub", "Name");
    }

    @Test
    void shouldFallbackToAnonymousWhenJwtHasNoRelevantClaims() throws ServletException, IOException {
        assertSubject(new JwtAuthenticationToken(jwt(Map.of("scope", "read"))), "anonymous", "anonymous");
    }

    @Test
    void shouldPutAnonymousWhenPrincipalIsNotJwt() throws ServletException, IOException {
        assertSubject(new TestingAuthenticationToken("subject", "password"), "anonymous", "anonymous");
    }

    private void assertSubject(final Authentication authentication, final String id, final String name) throws ServletException, IOException {
        if (authentication == null) {
            SecurityContextHolder.clearContext();
        } else {
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        final var captured = new ArrayList<String>();
        subjectFilter.doFilter(request, response, (_, _) -> captured.addAll(List.of(MDC.get("subject.id"), MDC.get("subject.name"))));
        Assertions.assertThat(captured).containsExactly(id, name);
        Assertions.assertThat(MDC.get("subject.id")).isNull();
        Assertions.assertThat(MDC.get("subject.name")).isNull();
    }

    private Jwt jwt(final Map<String, Object> claims) {
        return new Jwt("token", Instant.now(), Instant.now().plusSeconds(3600), Map.of("alg", "none"), claims);
    }
}
