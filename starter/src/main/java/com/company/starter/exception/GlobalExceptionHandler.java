package com.company.starter.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.CustomLog;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@NullMarked
@CustomLog
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ProblemDetail> handle(final HttpClientErrorException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(exception.getResponseBodyAs(ProblemDetail.class));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public @Nullable ResponseEntity<Object> handle(final ConstraintViolationException exception, final WebRequest request) {
        return handleExceptionInternal(exception, ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage()), HttpHeaders.EMPTY, HttpStatus.BAD_REQUEST, request);
    }

    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<Object> handle(final Exception exception, final WebRequest request) {
        final var status = switch (exception) {
            case AccessDeniedException _ -> HttpStatus.FORBIDDEN;
            case DuplicateKeyException _ -> HttpStatus.CONFLICT;
            case HttpServerErrorException _ -> HttpStatus.BAD_GATEWAY;
            case ResourceAccessException _ -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };

        return handleExceptionInternal(exception, null, HttpHeaders.EMPTY, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(final Exception exception, final @Nullable Object body, final HttpHeaders headers, final HttpStatusCode status, final WebRequest request) {
        if (status.is5xxServerError()) log.at().error().marker("Exception").message("Error").exception(exception).log();
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }
}
