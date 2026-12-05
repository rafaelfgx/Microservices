package com.company.starter.validators.username;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class UsernameValidatorTest {
    private final UsernameValidator usernameValidator = new UsernameValidator();

    @Test
    void shouldAcceptUsernameWithoutAtSign() {
        Assertions.assertTrue(usernameValidator.isValid("username", null));
        Assertions.assertTrue(usernameValidator.isValid(null, null));
    }

    @Test
    void shouldRejectUsernameContainingAtSign() {
        Assertions.assertFalse(usernameValidator.isValid("username@mail.com", null));
    }
}
