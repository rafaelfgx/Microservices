package com.company.authservice.auth;

import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

public record PasswordlessOtpRequest(@NotBlank String login) {
    public PasswordlessOtpRequest {
        login = StringUtils.lowerCase(login);
    }
}
