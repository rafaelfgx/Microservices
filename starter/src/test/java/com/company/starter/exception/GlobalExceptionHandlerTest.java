package com.company.starter.exception;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.beans.PropertyChangeEvent;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

class GlobalExceptionHandlerTest {
    GlobalExceptionHandler globalExceptionHandler = new GlobalExceptionHandler();
    WebRequest request = new ServletWebRequest(new MockHttpServletRequest());

    @ParameterizedTest
    @MethodSource("exceptionsWithoutBody")
    void shouldHandleWithoutBodyWhenExceptionOccurs(final Exception exception, final HttpStatus status) {
        assertionsWithoutBody(globalExceptionHandler.handle(exception, request), status);
    }

    @ParameterizedTest
    @MethodSource("frameworkExceptions")
    void shouldHandleWithProblemDetailWhenFrameworkExceptionOccurs(final Exception exception, final HttpStatus status) throws Exception {
        assertions(globalExceptionHandler.handleException(exception, request), status);
    }

    @Test
    void shouldHandleWithProblemDetailWhenHttpClientErrorExceptionOccurs() {
        final var problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Message");
        final var exception = new HttpClientErrorException(HttpStatus.CONFLICT, "Conflict", null, null, null);
        exception.setBodyConvertFunction(_ -> problemDetail);
        final var response = globalExceptionHandler.handle(exception);
        Assertions.assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Assertions.assertThat(response.getBody()).isSameAs(problemDetail);
    }

    @Test
    void shouldHandleAsBadRequestWhenConstraintViolationExceptionOccurs() {
        final var path = Mockito.mock(Path.class);
        Mockito.when(path.toString()).thenReturn("field");
        final ConstraintViolation<?> violation = Mockito.mock(ConstraintViolation.class);
        Mockito.when(violation.getPropertyPath()).thenReturn(path);
        Mockito.when(violation.getMessage()).thenReturn("must not be null");
        final var exception = new ConstraintViolationException(Set.of(violation));
        assertions(globalExceptionHandler.handle(exception, request), HttpStatus.BAD_REQUEST, "field: must not be null");
    }

    @Test
    void shouldResolveFieldErrorsWhenMessageSourceIsConfigured() throws Exception {
        final var messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("starter");
        globalExceptionHandler.setMessageSource(messageSource);
        final var bindingResult = Mockito.mock(BindingResult.class);
        Mockito.when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError("name", "NotBlank"), fieldError("email", "Email")));
        final var exception = new MethodArgumentNotValidException(Mockito.mock(MethodParameter.class), bindingResult);
        assertions(globalExceptionHandler.handleException(exception, request), HttpStatus.BAD_REQUEST, "Invalid request: name: must not be blank, and email: must be a valid email address");
    }

    @Test
    void shouldHandleAsNotFoundWhenApplicationExceptionOccurs() throws Exception {
        final var exception = Error.NOT_FOUND.exception();
        assertions(globalExceptionHandler.handleException(exception, request), HttpStatus.NOT_FOUND, Error.NOT_FOUND.getMessage());
    }

    @Test
    void shouldHandleAsConflictWhenApplicationExceptionOccursWithCause() throws Exception {
        final var cause = new IllegalArgumentException("conflict");
        final var exception = Error.CONFLICT.exception(cause);
        assertions(globalExceptionHandler.handleException(exception, request), HttpStatus.CONFLICT, Error.CONFLICT.getMessage());
        Assertions.assertThat(exception.getCause()).isSameAs(cause);
    }

    private static Stream<Arguments> exceptionsWithoutBody() {
        return Stream.of(
            Arguments.of(new AccessDeniedException("Message"), HttpStatus.FORBIDDEN),
            Arguments.of(new DuplicateKeyException("Message"), HttpStatus.CONFLICT),
            Arguments.of(new HttpServerErrorException(HttpStatus.INTERNAL_SERVER_ERROR, "Message"), HttpStatus.BAD_GATEWAY),
            Arguments.of(new ResourceAccessException("Message"), HttpStatus.BAD_GATEWAY),
            Arguments.of(new RuntimeException("Message"), HttpStatus.INTERNAL_SERVER_ERROR)
        );
    }

    private static Stream<Arguments> frameworkExceptions() {
        return Stream.of(
            Arguments.of(new ResponseStatusException(HttpStatus.NOT_FOUND, "Message"), HttpStatus.NOT_FOUND),
            Arguments.of(new NoResourceFoundException(HttpMethod.GET, "requestUri", "resourcePath"), HttpStatus.NOT_FOUND),
            Arguments.of(new HttpRequestMethodNotSupportedException("PATCH"), HttpStatus.METHOD_NOT_ALLOWED),
            Arguments.of(new HttpMediaTypeNotSupportedException("Message"), HttpStatus.UNSUPPORTED_MEDIA_TYPE),
            Arguments.of(new MissingServletRequestParameterException("name", "String"), HttpStatus.BAD_REQUEST),
            Arguments.of(new HandlerMethodValidationException(Mockito.mock(MethodValidationResult.class)), HttpStatus.BAD_REQUEST),
            Arguments.of(new HttpMessageNotReadableException("Message", Mockito.mock()), HttpStatus.BAD_REQUEST),
            Arguments.of(new MethodArgumentTypeMismatchException("abc", Long.class, "age", Mockito.mock(MethodParameter.class), new IllegalArgumentException()), HttpStatus.BAD_REQUEST),
            Arguments.of(new TypeMismatchException(new PropertyChangeEvent(new Object(), "age", null, "abc"), Long.class), HttpStatus.BAD_REQUEST),
            Arguments.of(new MethodArgumentNotValidException(Mockito.mock(MethodParameter.class), Mockito.mock(BindingResult.class)), HttpStatus.BAD_REQUEST),
            Arguments.of(new AsyncRequestTimeoutException(), HttpStatus.SERVICE_UNAVAILABLE),
            Arguments.of(new ErrorResponseException(HttpStatus.CONFLICT), HttpStatus.CONFLICT)
        );
    }

    private static FieldError fieldError(final String field, final String code) {
        final var argument = new DefaultMessageSourceResolvable(new String[]{"user." + field, field}, field);
        return new FieldError("user", field, null, false, new String[]{code + ".user." + field, code + "." + field, code}, new Object[]{argument}, null);
    }

    private static ProblemDetail problemDetail(final ResponseEntity<?> response) {
        return Assertions.assertThat(response.getBody()).asInstanceOf(InstanceOfAssertFactories.type(ProblemDetail.class)).actual();
    }

    private static void assertionsWithoutBody(final ResponseEntity<?> response, final HttpStatus status) {
        Assertions.assertThat(response).isNotNull();
        Assertions.assertThat(response.getStatusCode()).isEqualTo(status);
        Assertions.assertThat(response.getBody()).isNull();
    }

    private static void assertions(final ResponseEntity<?> response, final HttpStatus status) {
        Assertions.assertThat(response).isNotNull();
        Assertions.assertThat(response.getStatusCode()).isEqualTo(status);
        Assertions.assertThat(problemDetail(response).getStatus()).isEqualTo(status.value());
    }

    private static void assertions(final ResponseEntity<?> response, final HttpStatus status, final String detail) {
        assertions(response, status);
        Assertions.assertThat(problemDetail(response).getDetail()).isEqualTo(detail);
    }
}
