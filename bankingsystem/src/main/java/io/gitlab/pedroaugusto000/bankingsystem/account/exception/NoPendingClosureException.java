package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class NoPendingClosureException extends BusinessException {
    public NoPendingClosureException() {

        super(
                "NO_PENDING_CLOSURE_REQUEST",
                "No pending closure request.",
                "There is no pending closure request to confirm.",
                HttpStatus.CONFLICT
        );
    }
}
