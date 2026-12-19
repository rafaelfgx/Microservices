package com.company.starter.mediator;

import com.company.starter.mediator.handlers.HandlerImpl;
import com.company.starter.mediator.handlers.IdRequestHandlerImpl;
import com.company.starter.mediator.handlers.RequestHandlerImpl;
import com.company.starter.mediator.handlers.RequestResponseHandlerImpl;
import com.company.starter.mediator.handlers.ResponseHandlerImpl;
import jakarta.validation.ConstraintViolationException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;

import java.util.UUID;

@SpringBootTest(classes = {
    ValidationAutoConfiguration.class,
    Mediator.class,
    HandlerImpl.class,
    IdRequestHandlerImpl.class,
    RequestHandlerImpl.class,
    ResponseHandlerImpl.class,
    RequestResponseHandlerImpl.class
})
class MediatorTest {
    @Autowired
    Mediator mediator;

    @Test
    void shouldExecuteHandlerWhenHandlerIsDispatched() {
        mediator.handle(HandlerImpl.class);
    }

    @Test
    void shouldExecuteHandlerWhenRequestIsDispatched() {
        mediator.handleRequest(RequestHandlerImpl.class, new Request("message"));
    }

    @Test
    void shouldThrowWhenRequestIsInvalid() {
        Assertions.assertThatThrownBy(() -> mediator.handleRequest(RequestHandlerImpl.class, new Request(" "))).isInstanceOf(ConstraintViolationException.class);
        Assertions.assertThatThrownBy(() -> mediator.handle(RequestResponseHandlerImpl.class, new Request(" "))).isInstanceOf(ConstraintViolationException.class);
    }

    @Test
    void shouldReturnResponseWhenResponseHandlerIsDispatched() {
        final var response = mediator.handleResponse(ResponseHandlerImpl.class);
        Assertions.assertThat(response.message()).isEqualTo("ResponseHandler");
    }

    @Test
    void shouldReturnResponseWhenRequestResponseHandlerIsDispatched() {
        final var response = mediator.handle(RequestResponseHandlerImpl.class, new Request("message"));
        Assertions.assertThat(response.message()).isEqualTo("RequestResponseHandler");
    }

    @Test
    void shouldReturnIdWhenIdRequestIsDispatched() {
        final var id = UUID.randomUUID();
        Assertions.assertThat(mediator.handle(IdRequestHandlerImpl.class, new IdRequest(id))).isEqualTo(id);
    }

    @Test
    void shouldThrowWhenIdRequestHasNoId() {
        Assertions.assertThatThrownBy(() -> mediator.handle(IdRequestHandlerImpl.class, new IdRequest(null))).isInstanceOf(ConstraintViolationException.class);
    }
}
