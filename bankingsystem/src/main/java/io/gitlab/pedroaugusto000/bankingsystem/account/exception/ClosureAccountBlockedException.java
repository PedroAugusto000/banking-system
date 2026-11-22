package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.time.Instant;

public class ClosureAccountBlockedException extends BusinessException {

    private final Instant blockedUntil;

    public ClosureAccountBlockedException(Instant blockedUntil) {
        super(
                "CLOSURE_ACCOUNT_BLOCKED",
                "Too many requests.",
                "Too many request. Try again in " + blockedUntil + ".",
                HttpStatus.TOO_MANY_REQUESTS
        );
        this.blockedUntil = blockedUntil;
    }

    public Instant getBlockedUntil() {
        return blockedUntil;
    }
}
