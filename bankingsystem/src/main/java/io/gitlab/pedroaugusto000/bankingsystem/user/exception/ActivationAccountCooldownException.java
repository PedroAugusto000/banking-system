package io.gitlab.pedroaugusto000.bankingsystem.user.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ActivationAccountCooldownException extends BusinessException {
    public ActivationAccountCooldownException() {

        super(
                "ATTEMPTS_EXCEEDED",
                "Too many requests.",
                "You made too many requests for activate your account. Please, try again later.",
                HttpStatus.TOO_MANY_REQUESTS
        );
    }
}
