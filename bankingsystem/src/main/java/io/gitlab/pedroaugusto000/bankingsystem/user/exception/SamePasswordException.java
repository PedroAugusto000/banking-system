package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class SamePasswordException extends BusinessException {
    public SamePasswordException() {

        super(
                "SAME_PASSWORD",
                "Same current and new password.",
                "New password cannot be the same as the current password.",
                HttpStatus.UNPROCESSABLE_ENTITY
                );
    }
}
