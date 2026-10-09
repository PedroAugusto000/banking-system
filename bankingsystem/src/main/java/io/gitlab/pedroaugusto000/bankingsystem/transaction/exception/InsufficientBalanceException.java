package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends BusinessException {
    public InsufficientBalanceException() {

        super(
                "INSUFFICIENT_BALANCE",
                "Insufficient balance.",
                "Insufficient balance to complete the transaction.",
                HttpStatus.UNPROCESSABLE_ENTITY
                );
    }
}
