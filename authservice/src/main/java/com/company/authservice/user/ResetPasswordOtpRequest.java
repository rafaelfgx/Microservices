package com.company.authservice.user;

import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;

public record ResetPasswordOtpRequest(@NotBlank String login) {
    public ResetPasswordOtpRequest {
        login = StringUtils.lowerCase(login, Locale.ROOT);
    }
}
