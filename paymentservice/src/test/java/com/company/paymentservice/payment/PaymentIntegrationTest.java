package com.company.paymentservice.payment;

import com.company.paymentservice.payment.domains.Order;
import com.company.paymentservice.payment.domains.Payment;
import com.company.paymentservice.payment.domains.PaymentStatus;
import com.company.paymentservice.payment.responses.PaymentResponse;
import com.company.paymentservice.shared.Data;
import com.company.paymentservice.shared.SpringBootTestConfiguration;
import org.assertj.core.api.Assertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@AutoConfigureMockMvc(addFilters = false)
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
class PaymentIntegrationTest {
    @Autowired
    MockMvcTester mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    MongoTemplate mongo;

    @BeforeEach
    void beforeEach() {
        mongo.getDb().drop();
    }

    @Test
    void shouldReturnNotFoundWhenNoPaymentsExist() {
        final var result = mvc.get().uri("/payments").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenPaymentsExist() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnNotFoundWhenPaymentDoesNotExist() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments/{id}", UUID.randomUUID()).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenPaymentExists() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments/{id}", Data.PAYMENT_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().convertTo(PaymentResponse.class).isEqualTo(Data.PAYMENT_RESPONSE);
    }

    @Test
    void shouldReturnNotFoundWhenPaymentDoesNotExistForOrder() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments/orders/{orderId}", UUID.randomUUID()).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenPaymentExistsForOrder() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments/orders/{orderId}", Data.ORDER_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().convertTo(PaymentResponse.class).isEqualTo(Data.PAYMENT_RESPONSE);
    }

    @Test
    void shouldReturnNotFoundWhenNoPaymentsExistWithStatus() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.get().uri("/payments/statuses/{status}", PaymentStatus.APPROVED).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWithOnlyPaymentsWithStatus() {
        mongo.save(Data.PAYMENT);
        mongo.save(new Payment(UUID.randomUUID(), new Order(UUID.randomUUID()), PaymentStatus.APPROVED, Instant.EPOCH, Instant.EPOCH, null));
        final var result = mvc.get().uri("/payments/statuses/{status}", PaymentStatus.PENDING).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.content[*].id").asArray().containsExactly(Data.PAYMENT_ID.toString());
    }

    @Test
    void shouldReturnBadRequestWhenStatusIsInvalid() {
        final var result = mvc.get().uri("/payments/statuses/{status}", "INVALID").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void shouldReturnNoContentWhenApprovingPayment() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.patch().uri("/payments/{id}/approve", Data.PAYMENT_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        final var payment = mongo.findById(Data.PAYMENT_ID, Payment.class);
        Assertions.assertThat(payment).isNotNull();
        Assertions.assertThat(payment.getStatus()).isEqualTo(PaymentStatus.APPROVED);
        Assertions.assertThat(payment.getApprovedAt()).isNotNull();
        Assertions.assertThat(payment.getCanceledAt()).isNull();
    }

    @Test
    void shouldReturnNoContentWhenApprovingPaymentThatDoesNotExist() {
        final var result = mvc.patch().uri("/payments/{id}/approve", Data.PAYMENT_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Payment.class)).isEmpty();
    }

    @Test
    void shouldReturnNoContentWhenCancelingPayment() {
        mongo.save(Data.PAYMENT);
        final var result = mvc.patch().uri("/payments/{id}/cancel", Data.PAYMENT_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        final var payment = mongo.findById(Data.PAYMENT_ID, Payment.class);
        Assertions.assertThat(payment).isNotNull();
        Assertions.assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CANCELED);
        Assertions.assertThat(payment.getCanceledAt()).isNotNull();
        Assertions.assertThat(payment.getApprovedAt()).isNull();
    }

    @Test
    void shouldReturnNoContentWhenCancelingPaymentThatDoesNotExist() {
        final var result = mvc.patch().uri("/payments/{id}/cancel", Data.PAYMENT_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findAll(Payment.class)).isEmpty();
    }

    @Test
    void shouldCreatePaymentWhenOrderCreatedEventIsSent() {
        kafka.send("orders.created", json.writeValueAsString(Data.ORDER_EVENT_CREATED));
        final var criteria = Criteria.where("order.id").is(Data.ORDER_ID).and("status").is(PaymentStatus.PENDING);
        Awaitility.waitAtMost(Duration.ofMinutes(1)).until(() -> mongo.exists(Query.query(criteria), Payment.class));
    }
}
