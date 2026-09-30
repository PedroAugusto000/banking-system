package io.gitlab.pedroaugusto000.bankingsystem.application.handler;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.ErrorResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidCredentials(
            InvalidCredentialsException ex,
            HttpServletRequest request
    ) {
        ErrorResponseDTO body = new ErrorResponseDTO(
                "Invalid credentials.",
                HttpStatus.UNAUTHORIZED.value(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now(),
                "INVALID_CREDENTIALS"
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(
            BadCredentialsException ex,
            HttpServletRequest request
    ) {
        ErrorResponseDTO body = new ErrorResponseDTO(
                "Invalid credentials.",
                HttpStatus.UNAUTHORIZED.value(),
                "Cpf or password invalid.",
                request.getRequestURI(),
                Instant.now(),
                "INVALID_CREDENTIALS"
        );

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler(UserLockedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUserLocked(
            UserLockedException ex,
            HttpServletRequest request
    ) {
        ErrorResponseDTO body = new ErrorResponseDTO(
                "Too many login attempts",
                HttpStatus.TOO_MANY_REQUESTS.value(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now(),
                "USER_LOCKED"
        );

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
                .body(body);
    }
}
