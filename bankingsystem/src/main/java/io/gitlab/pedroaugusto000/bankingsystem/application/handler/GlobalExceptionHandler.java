package io.gitlab.pedroaugusto000.bankingsystem.application.handler;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.ErrorResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.ErrorValidationDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.FieldErrorDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.ConcurrentTransactionException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorValidationDTO> handleValidationError(MethodArgumentNotValidException ex, HttpServletRequest request) {

        List<FieldErrorDTO> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new FieldErrorDTO(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();

        ErrorValidationDTO errorValidationDTO = new ErrorValidationDTO(
                "Validation error",
                HttpStatus.BAD_REQUEST.value(),
                "One or more fields are invalid.",
                request.getRequestURI(),
                Instant.now(),
                errors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorValidationDTO);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessException(HttpServletRequest request, BusinessException ex){
        ErrorResponseDTO body = new ErrorResponseDTO(
                ex.getTitle(),
                ex.getStatus().value(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now(),
                ex.getCode()
        );

        return ResponseEntity.status(ex.getStatus()).body(body);
    }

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

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleOptimisticLock(HttpServletRequest request) {
        ConcurrentTransactionException ex = new ConcurrentTransactionException();
        ErrorResponseDTO body = new ErrorResponseDTO(
                ex.getTitle(),
                ex.getStatus().value(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now(),
                ex.getCode()
        );
        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGenericInternalServerError(HttpServletRequest request) {
        ErrorResponseDTO erro = new ErrorResponseDTO(
                "Internal Server Error.",
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "An unexpected error occurred. Please try again later.",
                request.getRequestURI(),
                Instant.now(),
                "INTERNAL_ERROR"
        );

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(erro);
    }
}
