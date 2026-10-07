package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidClosureCodeException extends BusinessException {
    public InvalidClosureCodeException() {

        super(
                "INVALID_CLOSURE_TOKEN",
                "Invalid closure token.",
                "Invalid confirmation token.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
