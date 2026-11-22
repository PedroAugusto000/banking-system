package io.gitlab.pedroaugusto000.bankingsystem.auth.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidRefreshTokenException extends BusinessException {
    public InvalidRefreshTokenException() {
        super(
                "INVALID_REFRESH_TOKEN",
                "Invalid refresh token.",
                "Invalid or expired refresh token.",
                HttpStatus.UNAUTHORIZED
        );
    }
}
