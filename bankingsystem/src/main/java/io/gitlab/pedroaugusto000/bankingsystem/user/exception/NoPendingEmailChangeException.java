package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class NoPendingEmailChangeException extends BusinessException {
    public NoPendingEmailChangeException() {

        super(
                "NO_PENDING_EMAIL_CHANGE",
                "No pending change.",
                "There is no pending email change to confirm.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
