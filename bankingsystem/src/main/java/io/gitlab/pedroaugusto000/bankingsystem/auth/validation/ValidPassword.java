package io.gitlab.pedroaugusto000.bankingsystem.auth.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordValidator.class)
public @interface ValidPassword {

    String message() default "Password must be between 8 and 32 characters long and contain at least 1 uppercase letter, 1 lowercase letter, 1 number, and 1 special character ($#%&)";
    Class<?>[] groups() default {};
    Class<? extends Payload[]>[] payload() default {};
}
