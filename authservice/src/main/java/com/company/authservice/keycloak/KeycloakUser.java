package com.company.authservice.keycloak;

import com.company.authservice.user.SaveUserRequest;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder
public record KeycloakUser(
    UUID id,
    String firstName,
    String lastName,
    String username,
    String email,
    Boolean emailVerified,
    Boolean enabled,
    List<KeycloakCredential> credentials) {
    public static KeycloakUser create(final SaveUserRequest request) {
        return KeycloakUser
            .builder()
            .firstName(UUID.randomUUID().toString())
            .lastName(UUID.randomUUID().toString())
            .username(request.username())
            .email(request.email())
            .emailVerified(false)
            .enabled(true)
            .credentials(List.of(KeycloakCredential.password(request.password())))
            .build();
    }

    public boolean verified() {
        return Boolean.TRUE.equals(emailVerified);
    }

    public boolean replaceable() {
        return email != null && !verified() && !Boolean.FALSE.equals(enabled);
    }
}
