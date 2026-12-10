package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidActivationCodeException extends BusinessException {

    public InvalidActivationCodeException() {
        super(
                "INVALID_ACTIVATION_CODE",
                "Invalid activation code.",
                "The activation code is invalid or expired.",
                HttpStatus.BAD_REQUEST
        );
    }
}
