package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class EmailInUseException extends BusinessException {
    public EmailInUseException() {

        super(
                "EMAIL_ALREADY_IN_USE",
                "Email already in use.",
                "This email is already in use.",
                HttpStatus.CONFLICT
        );
    }
}
