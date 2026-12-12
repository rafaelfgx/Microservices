package com.company.starter.validators.password;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordValidatorTest {
    private final PasswordValidator passwordValidator = new PasswordValidator();

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "P@$$w0rd10")
    void shouldAcceptValidPassword(final String password) {
        Assertions.assertTrue(passwordValidator.isValid(password, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"P@$$w0rd1", "p@$$w0rd10", "P@$$W0RD10", "P@$$wordab", "Passw0rd10"})
    void shouldRejectInvalidPassword(final String password) {
        Assertions.assertFalse(passwordValidator.isValid(password, null));
    }
}
