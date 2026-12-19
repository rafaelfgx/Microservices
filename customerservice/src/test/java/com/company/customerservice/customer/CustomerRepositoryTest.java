package com.company.customerservice.customer;

import com.company.customerservice.customer.domains.Customer;
import com.company.customerservice.customer.responses.CustomerResponse;
import com.company.customerservice.shared.Data;
import com.company.customerservice.shared.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.List;
import java.util.UUID;

@Import(MongoTestConfiguration.class)
@DataMongoTest
class CustomerRepositoryTest {
    @Autowired
    MongoTemplate mongo;

    @Autowired
    CustomerRepository repository;

    @BeforeEach
    void beforeEach() {
        mongo.getCollectionNames().forEach(collection -> mongo.remove(new Query(), collection));
    }

    @Test
    void shouldReturnOnlyMatchingCustomersWhenFindingByEmailOrUsername() {
        final var emailOwner = new Customer(UUID.randomUUID(), Data.NAME, "stale@mail.com", "another");
        final var usernameOwner = new Customer(UUID.randomUUID(), Data.NAME, "another@mail.com", "stale");
        repository.saveAll(List.of(Data.CUSTOMER, emailOwner, usernameOwner));
        Assertions.assertThat(repository.findByEmailOrUsername(emailOwner.getEmail(), usernameOwner.getUsername())).containsExactlyInAnyOrder(emailOwner, usernameOwner);
    }

    @Test
    void shouldReturnEmptyListWhenNoCustomersExist() {
        final var customers = repository.findBy(Data.LIST_CUSTOMER_REQUEST);
        Assertions.assertThat(customers).isEmpty();
    }

    @Test
    void shouldReturnNonEmptyListWhenCustomersExist() {
        repository.save(Data.CUSTOMER);
        final var customers = repository.findBy(Data.LIST_CUSTOMER_REQUEST);
        Assertions.assertThat(customers.get().toList().getFirst()).isEqualTo(Data.CUSTOMER_RESPONSE);
    }

    @Test
    void shouldReturnEmptyWhenCustomerDoesNotExist() {
        final var customer = repository.findById(Data.CUSTOMER.getId(), CustomerResponse.class);
        Assertions.assertThat(customer).isEmpty();
    }

    @Test
    void shouldReturnNonEmptyWhenCustomerExists() {
        repository.save(Data.CUSTOMER);
        final var customer = repository.findById(Data.CUSTOMER.getId(), CustomerResponse.class);
        Assertions.assertThat(customer).contains(Data.CUSTOMER_RESPONSE);
    }
}
