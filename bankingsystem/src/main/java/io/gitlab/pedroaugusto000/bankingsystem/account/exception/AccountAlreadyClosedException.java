package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AccountAlreadyClosedException extends BusinessException {
    public AccountAlreadyClosedException() {
        super(
               "ACCOUNT_ALREADY_CLOSED",
                "Account already closed.",
                "The account is already closed.",
                HttpStatus.CONFLICT
                );
    }
}
