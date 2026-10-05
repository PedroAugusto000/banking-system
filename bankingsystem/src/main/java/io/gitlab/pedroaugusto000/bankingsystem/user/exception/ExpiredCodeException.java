package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ExpiredCodeException extends BusinessException {
    public ExpiredCodeException() {

        super(
                "EXPIRED_CODE",
                "Expired code.",
                "The confirmation code has expired. Request a new one.",
                HttpStatus.UNPROCESSABLE_ENTITY
                );
    }
}
