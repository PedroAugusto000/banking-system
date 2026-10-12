package io.gitlab.pedroaugusto000.bankingsystem.transaction.exception;

import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class InvalidDateRangeException extends BusinessException {
    public InvalidDateRangeException() {
        super(
                "INVALID_DATE_RANGE",
                "Invalid date range",
                "The start date must be before or equal to the end date.",
                HttpStatus.BAD_REQUEST
        );
    }
}