package com.company.authservice.user;

import com.company.starter.validators.password.Password;
import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

public record ResetPasswordRequest(@NotBlank String login, @NotBlank String otp, @NotBlank @Password String newPassword) {
    public ResetPasswordRequest {
        login = StringUtils.lowerCase(login);
    }
}
