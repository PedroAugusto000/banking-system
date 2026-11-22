package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AccountNotActiveException extends BusinessException {
    public AccountNotActiveException(String message) {

        super(
                "ACCOUNT_NOT_ACTIVE",
                "Destination account is blocked or closed.",
                message,
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
