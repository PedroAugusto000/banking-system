package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ExpiredClosureCodeException extends BusinessException {
    public ExpiredClosureCodeException() {

        super(
                "CLOSURE_TOKEN_EXPIRED",
                "Expired closure token.",
                "Confirmation token has expired. Request a new one.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
