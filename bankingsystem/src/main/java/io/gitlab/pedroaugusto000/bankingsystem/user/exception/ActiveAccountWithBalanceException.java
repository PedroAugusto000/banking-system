package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ActiveAccountWithBalanceException extends BusinessException {
    public ActiveAccountWithBalanceException() {

        super(
                "ACTIVE_ACCOUNTS_EXIST",
                "Active account with balance.",
                "Cannot deactivate user with active accounts containing balance different from zero.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
