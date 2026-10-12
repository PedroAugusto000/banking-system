package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class SameAccountTransferException extends BusinessException {
    public SameAccountTransferException() {

        super(
                "SAME_ACCOUNT_TRANSFER",
                "The source and destination accounts cannot be the same.",
                "Cannot transfer funds to the same account.",
                HttpStatus.UNPROCESSABLE_ENTITY
                );
    }
}
