package com.company.authservice.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;
import java.util.UUID;

public record PasswordlessRequest(@NotBlank String login, @NotNull UUID otpId, @NotBlank String otp) {
    public PasswordlessRequest {
        login = StringUtils.lowerCase(login, Locale.ROOT);
    }
}
