package io.gitlab.pedroaugusto000.bankingsystem.application.handler;

import io.gitlab.pedroaugusto000.bankingsystem.application.dto.ErrorResponseDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.ErrorValidationDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.dto.FieldErrorDTO;
import io.gitlab.pedroaugusto000.bankingsystem.application.exception.BusinessException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.InvalidCredentialsException;
import io.gitlab.pedroaugusto000.bankingsystem.auth.exception.UserLockedException;
import io.gitlab.pedroaugusto000.bankingsystem.transaction.exception.ConcurrentTransactionException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorValidationDTO> handleValidationError(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        List<FieldErrorDTO> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new FieldErrorDTO(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();

        ErrorValidationDTO body = new ErrorValidationDTO(
                "Validation error",
                HttpStatus.BAD_REQUEST.value(),
                "One or more fields are invalid.",
                request.getRequestURI(),
                Instant.now(),
                errors
        );

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {

        Throwable cause = ex.getCause();

        if (cause instanceof InvalidFormatException ife
                && ife.getTargetType() != null
                && ife.getTargetType().isEnum()) {

            String field = ife.getPath().stream()
                    .map(ref -> ref.getPropertyName())
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining("."));

            String accepted = Arrays.stream(ife.getTargetType().getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));

            String message = "Invalid value. Accepted values: [" + accepted + "]";

            ErrorValidationDTO body = new ErrorValidationDTO(
                    "Validation error",
                    HttpStatus.BAD_REQUEST.value(),
                    "One or more fields are invalid.",
                    request.getRequestURI(),
                    Instant.now(),
                    List.of(new FieldErrorDTO(field, message))
            );
            return ResponseEntity.badRequest().body(body);
        }

        ErrorResponseDTO body = new ErrorResponseDTO(
                "Malformed request.",
                HttpStatus.BAD_REQUEST.value(),
                "Request body is missing or malformed.",
                request.getRequestURI(),
                Instant.now(),
                "MALFORMED_REQUEST"
        );
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponseDTO> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {
        return build(ex.getStatus(), ex.getTitle(), ex.getMessage(), ex.getCode(), request);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidCredentials(
            InvalidCredentialsException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Invalid credentials.",
                ex.getMessage(), "INVALID_CREDENTIALS", request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadCredentials(HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "Invalid credentials.",
                "Cpf or password invalid.", "INVALID_CREDENTIALS", request);
    }

    @ExceptionHandler(UserLockedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUserLocked(
            UserLockedException ex, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()));
        return build(HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts",
                ex.getMessage(), "USER_LOCKED", request, headers);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleOptimisticLock(HttpServletRequest request) {
        ConcurrentTransactionException ex = new ConcurrentTransactionException();
        return build(ex.getStatus(), ex.getTitle(), ex.getMessage(), ex.getCode(), request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleUnsupportedMediaType(HttpServletRequest request) {
        return build(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported media type.",
                "Content-Type is not supported.", "UNSUPPORTED_MEDIA_TYPE", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodNotAllowed(HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Method not allowed.",
                "HTTP method is not supported for this endpoint.", "METHOD_NOT_ALLOWED", request);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponseDTO> handleBadParameter(HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "Invalid parameter.",
                "A request parameter is missing or has an invalid value.", "INVALID_PARAMETER", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, "Not found.",
                "The requested resource was not found.", "NOT_FOUND", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleGenericInternalServerError(
            Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Internal Server Error.",
                "An unexpected error occurred. Please try again later.", "INTERNAL_ERROR", request);
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String title, String detail,
                                                   String code, HttpServletRequest request) {
        return build(status, title, detail, code, request, null);
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, String title, String detail,
                                                   String code, HttpServletRequest request,
                                                   HttpHeaders headers) {
        ErrorResponseDTO body = new ErrorResponseDTO(
                title, status.value(), detail, request.getRequestURI(), Instant.now(), code);

        ResponseEntity.BodyBuilder response = ResponseEntity.status(status);
        if (headers != null) {
            response.headers(headers);
        }
        return response.body(body);
    }
}
