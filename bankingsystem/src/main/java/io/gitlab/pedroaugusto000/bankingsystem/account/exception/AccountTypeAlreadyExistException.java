package io.gitlab.pedroaugusto000.bankingsystem.account.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class AccountTypeAlreadyExistException extends BusinessException {
    public AccountTypeAlreadyExistException() {

        super(
                "ACCOUNT_TYPE_ALREADY_EXISTS",
                "Account type already exists.",
                "User already has an active account of this type.",
                HttpStatus.CONFLICT
        );
    }
}
