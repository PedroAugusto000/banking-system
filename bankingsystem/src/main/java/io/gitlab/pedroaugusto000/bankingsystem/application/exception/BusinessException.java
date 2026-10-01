package io.gitlab.pedroaugusto000.bankingsystem.application.exception;

import org.springframework.http.HttpStatus;

public abstract class BusinessException extends RuntimeException {
    private final String code;
    private final String title;
    private final HttpStatus status;

    public BusinessException(String code, String title, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.title = title;
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
