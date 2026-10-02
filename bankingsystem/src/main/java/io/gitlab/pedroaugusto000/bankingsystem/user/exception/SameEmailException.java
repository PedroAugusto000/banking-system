package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class SameEmailException extends BusinessException {
    public SameEmailException() {

        super(
                "SAME_EMAIL",
                "Same email.",
                "New email cannot be the same as the current email.",
                HttpStatus.UNPROCESSABLE_ENTITY
        );
    }
}
