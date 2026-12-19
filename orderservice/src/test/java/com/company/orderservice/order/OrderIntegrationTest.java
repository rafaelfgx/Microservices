package com.company.orderservice.order;

import com.company.orderservice.order.domains.Customer;
import com.company.orderservice.order.domains.Order;
import com.company.orderservice.order.domains.OrderStatus;
import com.company.orderservice.order.requests.CreateOrderRequest;
import com.company.orderservice.order.responses.OrderResponse;
import com.company.orderservice.shared.Data;
import com.company.orderservice.shared.SpringBootTestConfiguration;
import org.assertj.core.api.Assertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@AutoConfigureMockMvc(addFilters = false)
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
class OrderIntegrationTest {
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
        mongo.getCollectionNames().forEach(collection -> mongo.remove(new Query(), collection));
    }

    @Test
    void shouldReturnNotFoundWhenNoOrdersExist() {
        final var result = mvc.get().uri("/orders").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenOrdersExist() {
        mongo.save(Data.ORDER);
        final var result = mvc.get().uri("/orders").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
    }

    @Test
    void shouldReturnNotFoundWhenOrderDoesNotExist() {
        mongo.save(Data.ORDER);
        final var result = mvc.get().uri("/orders/{id}", UUID.randomUUID()).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenOrderExists() {
        mongo.save(Data.ORDER);
        final var result = mvc.get().uri("/orders/{id}", Data.ORDER_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().convertTo(OrderResponse.class).isEqualTo(Data.ORDER_RESPONSE);
    }

    @Test
    void shouldReturnNotFoundWhenCustomerHasNoOrders() {
        mongo.save(Data.ORDER);
        final var result = mvc.get().uri("/orders/customers/{customerId}", UUID.randomUUID()).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOnlyCustomerOrdersWhenListingByCustomer() {
        mongo.save(Data.ORDER);
        mongo.save(new Order(UUID.randomUUID(), new Customer(UUID.randomUUID(), Data.NAME), List.of(Data.ITEM), OrderStatus.CREATED, Instant.EPOCH, null, null));
        final var result = mvc.get().uri("/orders/customers/{customerId}", Data.CUSTOMER_ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.content[*].id").asArray().containsExactly(Data.ORDER_ID.toString());
    }

    @Test
    void shouldReturnCreatedWhenCreatingOrder() {
        final var result = mvc.post().uri("/orders").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.CREATE_ORDER_REQUEST)).exchange();
        final var id = Assertions.assertThat(result).hasStatus(HttpStatus.CREATED).bodyJson().convertTo(UUID.class).actual();
        Assertions.assertThat(mongo.findOne(Query.query(Criteria.where("id").is(id)), Order.class)).isNotNull();
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void shouldReturnBadRequestWhenCustomerOrProductIsInvalid(final CreateOrderRequest request) {
        final var result = mvc.post().uri("/orders").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(mongo.findAll(Order.class)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("paymentEvents")
    void shouldChangeOrderStatusWhenPaymentEventIsConsumed(final String topic, final Object event, final OrderStatus status) {
        mongo.save(Data.ORDER);
        kafka.send(topic, json.writeValueAsString(event));
        final var criteria = Criteria.where("id").is(Data.ORDER_ID).and("status").is(status);
        Awaitility.waitAtMost(Duration.ofMinutes(1)).until(() -> mongo.exists(Query.query(criteria), Order.class));
    }

    private static Stream<CreateOrderRequest> invalidRequests() {
        final var customers = Stream.of(new CreateOrderRequest.CustomerRequest(null, Data.NAME), new CreateOrderRequest.CustomerRequest(Data.CUSTOMER_ID, null), new CreateOrderRequest.CustomerRequest(Data.CUSTOMER_ID, " "));
        final var products = Stream.of(new CreateOrderRequest.ProductRequest(null, Data.NAME), new CreateOrderRequest.ProductRequest(Data.PRODUCT_ID, null), new CreateOrderRequest.ProductRequest(Data.PRODUCT_ID, " "));
        return Stream.concat(
            customers.map(customer -> new CreateOrderRequest(customer, List.of(Data.ITEM_REQUEST))),
            products.map(product -> new CreateOrderRequest(Data.CUSTOMER_REQUEST, List.of(new CreateOrderRequest.ItemRequest(product, Data.QUANTITY, Data.PRICE))))
        );
    }

    private static Stream<Arguments> paymentEvents() {
        return Stream.of(
            Arguments.of("payments.approved", Data.PAYMENT_EVENT_APPROVED, OrderStatus.COMPLETED),
            Arguments.of("payments.canceled", Data.PAYMENT_EVENT_CANCELED, OrderStatus.CANCELED)
        );
    }
}
