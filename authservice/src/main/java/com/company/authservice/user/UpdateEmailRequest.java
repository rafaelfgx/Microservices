package com.company.authservice.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;

public record UpdateEmailRequest(@NotBlank @Email String email) {
    public UpdateEmailRequest {
        email = StringUtils.lowerCase(email, Locale.ROOT);
    }
}
