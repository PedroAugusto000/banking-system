package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AccountHasBalanceException extends BusinessException {
    public AccountHasBalanceException() {

        super(
                "ACCOUNT_HAS_BALANCE",
                "Account can not be closed.",
                "An account with a non-zero balance cannot be closed.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
