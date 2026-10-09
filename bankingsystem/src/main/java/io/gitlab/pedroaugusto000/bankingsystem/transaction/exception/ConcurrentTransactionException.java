package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ConcurrentTransactionException extends BusinessException {
    public ConcurrentTransactionException() {
        super(
                "CONCURRENT_TRANSACTION",
                "Transaction conflict.",
                "The account was updated by another operation. Please try again.",
                HttpStatus.CONFLICT
        );
    }
}
