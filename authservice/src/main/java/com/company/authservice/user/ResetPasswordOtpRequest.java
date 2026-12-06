package com.company.authservice.user;

import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

public record ResetPasswordOtpRequest(@NotBlank String login) {
    public ResetPasswordOtpRequest {
        login = StringUtils.lowerCase(login);
    }
}
