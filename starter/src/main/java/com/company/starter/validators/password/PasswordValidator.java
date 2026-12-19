package com.company.starter.validators.password;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PasswordValidator implements ConstraintValidator<Password, String> {
    private static final Pattern PATTERN = Pattern.compile("(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*\\d)(?=.*[^\\p{L}\\p{N}\\s]).{10,}");

    @Override
    public boolean isValid(final String password, final ConstraintValidatorContext context) {
        return password == null || PATTERN.matcher(password).matches();
    }
}
