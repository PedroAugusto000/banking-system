package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.time.Instant;

public class ChangeEmailBlockedException extends BusinessException {

    private final Instant blockedUntil;

    public ChangeEmailBlockedException(Instant blockedUntil) {
        super(
                "CHANGE_EMAIL_BLOCKED",
                "Too many requests.",
                "Too many email change requests. Try again later.",
                HttpStatus.TOO_MANY_REQUESTS
        );
        this.blockedUntil = blockedUntil;
    }

    public Instant getBlockedUntil() {
        return blockedUntil;
    }
}
