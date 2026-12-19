package com.company.authservice.user;

import com.company.starter.validators.password.Password;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;
import java.util.UUID;

public record ResetPasswordRequest(@NotBlank String login, @NotNull UUID otpId, @NotBlank String otp, @NotBlank @Password String newPassword) {
    public ResetPasswordRequest {
        login = StringUtils.lowerCase(login, Locale.ROOT);
    }
}
