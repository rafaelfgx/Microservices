package com.company.starter.clients.auth;

import com.company.starter.clients.auth.dtos.UpdateEmailRequest;
import com.company.starter.clients.auth.dtos.SaveUserRequest;
import com.company.starter.clients.auth.dtos.UserResponse;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

class AuthAmbassadorTest {
    final AuthClient authClient = Mockito.mock(AuthClient.class);
    final AuthAmbassador authAmbassador = new AuthAmbassador(authClient);
    final SaveUserRequest saveUserRequest = new SaveUserRequest("email@mail.com", "username", "password");

    @Test
    void shouldCallClientWhenSaving() {
        final var expected = ResponseEntity.ok(UUID.randomUUID());
        Mockito.when(authClient.save(saveUserRequest)).thenReturn(expected);
        final var response = authAmbassador.save(saveUserRequest);
        Assertions.assertThat(response).isSameAs(expected);
    }

    @Test
    void shouldCallClientWhenGetting() {
        final var id = UUID.randomUUID();
        final var expected = ResponseEntity.ok(new UserResponse(true));
        Mockito.when(authClient.get(id)).thenReturn(expected);
        Assertions.assertThat(authAmbassador.get(id)).isSameAs(expected);
    }

    @Test
    void shouldExistWhenUserIsFound() {
        final var id = UUID.randomUUID();
        Mockito.when(authClient.get(id)).thenReturn(ResponseEntity.ok(new UserResponse(true)));
        Assertions.assertThat(authAmbassador.exists(id)).isTrue();
    }

    @Test
    void shouldNotExistWhenUserIsNotFound() {
        final var id = UUID.randomUUID();
        Mockito.when(authClient.get(id)).thenReturn(ResponseEntity.notFound().build());
        Assertions.assertThat(authAmbassador.exists(id)).isFalse();
    }

    @Test
    void shouldCallClientWhenVerifying() {
        final var id = UUID.randomUUID();
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.verify(id)).thenReturn(expected);
        final var response = authAmbassador.verify(id);
        Assertions.assertThat(response).isSameAs(expected);
    }

    @Test
    void shouldCallClientWhenUpdatingEmail() {
        final var id = UUID.randomUUID();
        final var request = new UpdateEmailRequest("EMAIL@mail.com");
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.updateEmail(id, request)).thenReturn(expected);
        final var response = authAmbassador.updateEmail(id, request);
        Assertions.assertThat(response).isSameAs(expected);
        Assertions.assertThat(request.email()).isEqualTo("email@mail.com");
    }

    @Test
    void shouldCallClientWhenDeleting() {
        final var id = UUID.randomUUID();
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.delete(id)).thenReturn(expected);
        final var response = authAmbassador.delete(id);
        Assertions.assertThat(response).isSameAs(expected);
    }
}
