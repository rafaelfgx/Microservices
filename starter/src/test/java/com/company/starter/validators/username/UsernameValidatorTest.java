package com.company.starter.validators.username;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

class UsernameValidatorTest {
    private final UsernameValidator usernameValidator = new UsernameValidator();

    @Test
    void shouldAcceptWhenUsernameHasNoAtSign() {
        Assertions.assertThat(usernameValidator.isValid("username", null)).isTrue();
        Assertions.assertThat(usernameValidator.isValid(null, null)).isTrue();
    }

    @Test
    void shouldRejectWhenUsernameContainsAtSign() {
        Assertions.assertThat(usernameValidator.isValid("username@mail.com", null)).isFalse();
    }
}
