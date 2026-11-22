package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidCurrentPasswordException extends BusinessException {
    public InvalidCurrentPasswordException() {

        super(
                "INVALID_CURRENT_PASSWORD",
                "Invalid Password.",
                "Current password does not match.",
                HttpStatus.BAD_REQUEST
                );
    }
}
