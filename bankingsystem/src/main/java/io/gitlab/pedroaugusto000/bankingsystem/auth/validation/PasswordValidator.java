package io.gitlab.pedroaugusto000.bankingsystem.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 32;

    private static final Pattern CONTAINS_UPPERCASE = Pattern.compile("[A-Z]");
    private static final Pattern CONTAINS_LOWERCASE = Pattern.compile("[a-z]");
    private static final Pattern CONTAINS_NUMBER = Pattern.compile("[0-9]");
    private static final Pattern CONTAINS_SPECIAL_CH =
            Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?`~]");

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if(password == null) {
            return false;
        }

        if(password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
            return false;
        }

        return CONTAINS_UPPERCASE.matcher(password).find()
                && CONTAINS_LOWERCASE.matcher(password).find()
                && CONTAINS_NUMBER.matcher(password).find()
                && CONTAINS_SPECIAL_CH.matcher(password).find();
    }
}
