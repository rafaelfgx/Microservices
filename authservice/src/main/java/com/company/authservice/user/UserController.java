package com.company.authservice.user;

import com.company.authservice.keycloak.KeycloakService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Users")
@RequestMapping("/users")
@RequiredArgsConstructor
@RestController
public class UserController {
    private final KeycloakService keycloakService;

    @Operation(summary = "Save")
    @PostMapping
    public UUID save(@RequestBody @Valid final SaveUserRequest request) {
        return keycloakService.save(request);
    }

    @Operation(summary = "Get")
    @GetMapping("{id}")
    public ResponseEntity<UserResponse> get(@PathVariable final UUID id) {
        return ResponseEntity.of(keycloakService.get(id));
    }

    @Operation(summary = "Verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("{id}/verify")
    public void verify(@PathVariable final UUID id) {
        keycloakService.verify(id);
    }

    @Operation(summary = "Update Email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("{id}/email")
    public void updateEmail(@PathVariable final UUID id, @RequestBody @Valid final UpdateEmailRequest request) {
        keycloakService.updateEmail(id, request);
    }

    @Operation(summary = "Enable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("{id}/enable")
    public void enable(@PathVariable final UUID id) {
        keycloakService.enable(id);
    }

    @Operation(summary = "Disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("{id}/disable")
    public void disable(@PathVariable final UUID id) {
        keycloakService.disable(id);
    }

    @Operation(summary = "Logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("{id}/logout")
    public void logout(@PathVariable final UUID id) {
        keycloakService.logout(id);
    }

    @Operation(summary = "Delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("{id}")
    public void delete(@PathVariable final UUID id) {
        keycloakService.delete(id);
    }

    @Operation(summary = "Update Password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("update/password")
    public void updatePassword(@AuthenticationPrincipal final Jwt jwt, @RequestBody @Valid final UpdatePasswordRequest request) {
        keycloakService.updatePassword(request.withId(UUID.fromString(jwt.getSubject())));
    }

    @Operation(summary = "Reset Password")
    @PostMapping("reset/password/otp")
    public UUID resetPassword(@RequestBody @Valid final ResetPasswordOtpRequest request) {
        return keycloakService.resetPassword(request);
    }

    @Operation(summary = "Reset Password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PatchMapping("reset/password")
    public void resetPassword(@RequestBody @Valid final ResetPasswordRequest request) {
        keycloakService.resetPassword(request);
    }
}
