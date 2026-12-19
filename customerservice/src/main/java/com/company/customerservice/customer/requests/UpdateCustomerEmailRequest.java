package com.company.customerservice.customer.requests;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.With;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;
import java.util.UUID;

public record UpdateCustomerEmailRequest(
    @Schema(hidden = true) @With UUID id,
    @NotBlank @Email String email,
    @NotBlank String otp) {

    public UpdateCustomerEmailRequest {
        email = StringUtils.lowerCase(email, Locale.ROOT);
    }
}
