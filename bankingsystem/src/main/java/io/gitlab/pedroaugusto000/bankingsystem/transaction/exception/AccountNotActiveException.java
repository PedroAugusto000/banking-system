package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AccountNotActiveException extends BusinessException {
    public AccountNotActiveException() {

        super(
                "ACCOUNT_NOT_ACTIVE",
                "Destination account is blocked or closed.",
                "Cannot deposit funds into an inactive or closed account.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
