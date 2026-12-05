package com.company.authservice.auth;

import com.company.authservice.keycloak.KeycloakService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Auth")
@RequestMapping("/auth")
@RequiredArgsConstructor
@RestController
public class AuthController {
    private final KeycloakService keycloakService;

    @Operation(summary = "Auth")
    @PostMapping
    public AuthResponse auth(@RequestBody @Valid final AuthRequest request) {
        return keycloakService.auth(request);
    }

    @Operation(summary = "Passwordless")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("passwordless/otp")
    public void passwordless(@RequestBody @Valid final PasswordlessOtpRequest request) {
        keycloakService.passwordless(request);
    }

    @Operation(summary = "Passwordless")
    @PostMapping("passwordless")
    public AuthResponse passwordless(@RequestBody @Valid final PasswordlessRequest request) {
        return keycloakService.passwordless(request);
    }

    @Operation(summary = "Refresh")
    @PostMapping("refresh")
    public AuthResponse refresh(@RequestBody @Valid final RefreshRequest request) {
        return keycloakService.refresh(request);
    }

    @Operation(summary = "Get")
    @GetMapping
    public Jwt get(@AuthenticationPrincipal final Jwt jwt) {
        return jwt;
    }

    @Operation(summary = "Logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("logout")
    public void logout(@AuthenticationPrincipal final Jwt jwt) {
        keycloakService.logout(UUID.fromString(jwt.getSubject()));
    }
}
