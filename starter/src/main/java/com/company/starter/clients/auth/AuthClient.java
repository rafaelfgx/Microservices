package com.company.starter.clients.auth;

import com.company.starter.clients.auth.dtos.SaveUserRequest;
import com.company.starter.clients.auth.dtos.UpdateEmailRequest;
import com.company.starter.clients.auth.dtos.UserResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.annotation.ClientRegistrationId;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.PatchExchange;
import org.springframework.web.service.annotation.PostExchange;

import java.util.UUID;

@ClientRegistrationId("default")
public interface AuthClient {
    @PostExchange("users")
    ResponseEntity<UUID> save(@RequestBody final SaveUserRequest request);

    @GetExchange("users/{id}")
    ResponseEntity<UserResponse> get(@PathVariable final UUID id);

    @PatchExchange("users/{id}/verify")
    ResponseEntity<Void> verify(@PathVariable final UUID id);

    @PatchExchange("users/{id}/email")
    ResponseEntity<Void> updateEmail(@PathVariable final UUID id, @RequestBody final UpdateEmailRequest request);

    @DeleteExchange("users/{id}")
    ResponseEntity<Void> delete(@PathVariable final UUID id);
}
