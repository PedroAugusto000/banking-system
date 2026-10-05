package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidCodeEmailChangeException extends BusinessException {
    public InvalidCodeEmailChangeException() {

        super(
                "INVALID_CODE",
                "Invalid code.",
                "The confirmation code is invalid.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
