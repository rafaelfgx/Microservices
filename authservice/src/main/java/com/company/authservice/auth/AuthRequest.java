package com.company.authservice.auth;

import com.company.starter.validators.password.Password;
import jakarta.validation.constraints.NotBlank;

public record AuthRequest(@NotBlank String login, @NotBlank @Password String password) {
}
