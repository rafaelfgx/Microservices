package com.company.notificationservice.email;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.util.Map;

public record EmailEvent(
    @NotBlank @Pattern(regexp = "[a-z0-9-]+") String template,
    @NotBlank @Email String recipient,
    Map<String, String> variables) {
}
