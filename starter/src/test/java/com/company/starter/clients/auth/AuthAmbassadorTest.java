package com.company.starter.clients.auth;

import com.company.starter.clients.auth.dtos.UpdateEmailRequest;
import com.company.starter.clients.auth.dtos.SaveUserRequest;
import com.company.starter.clients.auth.dtos.UserResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

class AuthAmbassadorTest {
    final AuthClient authClient = Mockito.mock(AuthClient.class);
    final AuthAmbassador authAmbassador = new AuthAmbassador(authClient);
    final SaveUserRequest saveUserRequest = new SaveUserRequest("email@mail.com", "username", "password");

    @Test
    void shouldSave() {
        final var expected = ResponseEntity.ok(UUID.randomUUID());
        Mockito.when(authClient.save(saveUserRequest)).thenReturn(expected);
        final var response = authAmbassador.save(saveUserRequest);
        Assertions.assertSame(expected, response);
        Mockito.verify(authClient).save(saveUserRequest);
    }

    @Test
    void shouldGet() {
        final var id = UUID.randomUUID();
        final var expected = ResponseEntity.ok(new UserResponse(true));
        Mockito.when(authClient.get(id)).thenReturn(expected);
        Assertions.assertSame(expected, authAmbassador.get(id));
    }

    @Test
    void shouldExistWhenUserIsFound() {
        final var id = UUID.randomUUID();
        Mockito.when(authClient.get(id)).thenReturn(ResponseEntity.ok(new UserResponse(true)));
        Assertions.assertTrue(authAmbassador.exists(id));
    }

    @Test
    void shouldNotExistWhenUserIsNotFound() {
        final var id = UUID.randomUUID();
        Mockito.when(authClient.get(id)).thenReturn(ResponseEntity.notFound().build());
        Assertions.assertFalse(authAmbassador.exists(id));
    }

    @Test
    void shouldVerify() {
        final var id = UUID.randomUUID();
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.verify(id)).thenReturn(expected);
        final var response = authAmbassador.verify(id);
        Assertions.assertSame(expected, response);
        Mockito.verify(authClient).verify(id);
    }

    @Test
    void shouldUpdateEmail() {
        final var id = UUID.randomUUID();
        final var request = new UpdateEmailRequest("EMAIL@mail.com");
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.updateEmail(id, request)).thenReturn(expected);
        final var response = authAmbassador.updateEmail(id, request);
        Assertions.assertSame(expected, response);
        Assertions.assertEquals("email@mail.com", request.email());
        Mockito.verify(authClient).updateEmail(id, request);
    }

    @Test
    void shouldDelete() {
        final var id = UUID.randomUUID();
        final ResponseEntity<Void> expected = ResponseEntity.noContent().build();
        Mockito.when(authClient.delete(id)).thenReturn(expected);
        final var response = authAmbassador.delete(id);
        Assertions.assertSame(expected, response);
        Mockito.verify(authClient).delete(id);
    }
}
