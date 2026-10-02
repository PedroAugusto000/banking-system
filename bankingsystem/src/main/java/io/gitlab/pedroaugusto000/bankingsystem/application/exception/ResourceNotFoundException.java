package io.gitlab.pedroaugusto000.bankingsystem.application.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String title, String detail) {

        super(
                "NOT_FOUND",
                title,
                detail,
                HttpStatus.NOT_FOUND
        );
    }
}
