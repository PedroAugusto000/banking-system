package io.gitlab.pedroaugusto000.bankingsystem.application.exception;

import org.springframework.http.HttpStatus;

public class SendEmailException extends BusinessException {


    public SendEmailException() {
        super(
                "SEND_EMAIL_ERROR",
                "Failed to send email.",
                "We are unable to send notification for email.",
                HttpStatus.INTERNAL_SERVER_ERROR
        );
    }
}
