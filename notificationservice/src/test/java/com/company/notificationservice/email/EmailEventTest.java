package com.company.notificationservice.email;

import com.company.notificationservice.shared.Data;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EmailEventTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @ParameterizedTest
    @ValueSource(strings = {"otp", "order-created", "welcome2"})
    void shouldAcceptTemplateWhenNameIsSimple(final String template) {
        Assertions.assertThat(validator.validate(new EmailEvent(template, Data.EMAIL_RECIPIENT, Data.EMAIL_VARIABLES))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "../application", "templates/otp", "otp.html", "OTP"})
    void shouldRejectTemplateWhenNameIsNotSimple(final String template) {
        Assertions.assertThat(validator.validate(new EmailEvent(template, Data.EMAIL_RECIPIENT, Data.EMAIL_VARIABLES))).extracting(violation -> violation.getPropertyPath().toString()).contains("template");
    }
}
