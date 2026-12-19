package com.company.starter.validators.password;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordValidatorTest {
    private final PasswordValidator passwordValidator = new PasswordValidator();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "P@$$w0rd10")
    void shouldAcceptWhenPasswordIsValid(final String password) {
        Assertions.assertThat(passwordValidator.isValid(password, null)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"P@$$w0rd1", "p@$$w0rd10", "P@$$W0RD10", "P@$$wordab", "Passw0rd10"})
    void shouldRejectWhenPasswordIsInvalid(final String password) {
        Assertions.assertThat(passwordValidator.isValid(password, null)).isFalse();
    }
}
