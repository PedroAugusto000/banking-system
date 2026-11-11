package io.gitlab.pedroaugusto000.bankingsystem.auth.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidAccessTokenException extends BusinessException {

    public InvalidAccessTokenException() {
        super(
                "INVALID_ACCESS_TOKEN",
                "Invalid access token.",
                "Invalid or expired access token.",
                HttpStatus.UNAUTHORIZED
        );
    }
}