package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.time.Instant;

public class ChangeEmailConfirmBlockedException extends BusinessException {

    private final Instant blockedUntil;

    public ChangeEmailConfirmBlockedException(Instant blockedUntil) {
        super(
                "CHANGE_EMAIL_CONFIRM_BLOCKED",
                "Too many attempts",
                "Too many invalid codes. Try again later.",
                HttpStatus.TOO_MANY_REQUESTS
        );
        this.blockedUntil = blockedUntil;
    }

    public Instant getBlockedUntil() {
        return blockedUntil;
    }
}