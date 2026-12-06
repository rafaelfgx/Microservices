package com.company.authservice.auth;

import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

public record PasswordlessRequest(@NotBlank String login, @NotBlank String otp) {
    public PasswordlessRequest {
        login = StringUtils.lowerCase(login);
    }
}
