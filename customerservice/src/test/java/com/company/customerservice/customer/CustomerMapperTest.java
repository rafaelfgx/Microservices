package com.company.customerservice.customer;

import com.company.customerservice.customer.domains.Customer;
import com.company.customerservice.customer.requests.UpdateCustomerEmailRequest;
import com.company.customerservice.customer.requests.UpdateCustomerRequest;
import com.company.customerservice.shared.Data;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.UUID;

class CustomerMapperTest {
    private static final UUID ID = UUID.fromString(Data.ID);
    private final CustomerMapper mapper = Mappers.getMapper(CustomerMapper.class);

    @Test
    void shouldReturnNullWhenCreateCustomerRequestAndIdAreNull() {
        Assertions.assertThat(mapper.toCustomer(null, (UUID) null)).isNull();
    }

    @Test
    void shouldMapToCustomerWhenCreateCustomerRequestIsNull() {
        final var customer = mapper.toCustomer(null, ID);
        Assertions.assertThat(customer).hasAllNullFieldsOrPropertiesExcept("id");
        Assertions.assertThat(customer.getId()).isEqualTo(ID);
    }

    @Test
    void shouldMapToCustomerWhenIdIsNull() {
        final var customer = mapper.toCustomer(Data.CREATE_CUSTOMER_REQUEST, null);
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(new Customer(null, Data.NAME, Data.EMAIL, Data.USERNAME));
    }

    @Test
    void shouldMapToCustomerWhenCreateCustomerRequestAndIdAreValid() {
        final var customer = mapper.toCustomer(Data.CREATE_CUSTOMER_REQUEST, ID);
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(Data.CUSTOMER);
    }

    @Test
    void shouldReturnNullWhenCustomerAndUpdateCustomerRequestAreNull() {
        Assertions.assertThat(mapper.toCustomer(null, (UpdateCustomerRequest) null)).isNull();
    }

    @Test
    void shouldMapToCustomerWhenCustomerIsNull() {
        final var customer = mapper.toCustomer(null, Data.UPDATE_CUSTOMER_REQUEST);
        Assertions.assertThat(customer).hasAllNullFieldsOrPropertiesExcept("name");
        Assertions.assertThat(customer.getName()).isEqualTo(Data.NAME_UPDATED);
    }

    @Test
    void shouldMapToCustomerWhenUpdateCustomerRequestIsNull() {
        final var customer = mapper.toCustomer(Data.CUSTOMER, (UpdateCustomerRequest) null);
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(new Customer(ID, null, Data.EMAIL, Data.USERNAME));
    }

    @Test
    void shouldMapToCustomerWhenCustomerAndUpdateCustomerRequestAreValid() {
        final var customer = mapper.toCustomer(Data.CUSTOMER, Data.UPDATE_CUSTOMER_REQUEST);
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(new Customer(ID, Data.NAME_UPDATED, Data.EMAIL, Data.USERNAME));
    }

    @Test
    void shouldReturnNullWhenCustomerAndUpdateCustomerEmailRequestAreNull() {
        Assertions.assertThat(mapper.toCustomer(null, (UpdateCustomerEmailRequest) null)).isNull();
    }

    @Test
    void shouldMapToCustomerWhenCustomerIsNullAndUpdateCustomerEmailRequestIsValid() {
        final var customer = mapper.toCustomer(null, new UpdateCustomerEmailRequest(ID, Data.EMAIL, Data.OTP));
        Assertions.assertThat(customer).hasAllNullFieldsOrPropertiesExcept("email");
        Assertions.assertThat(customer.getEmail()).isEqualTo(Data.EMAIL);
    }

    @Test
    void shouldMapToCustomerWhenUpdateCustomerEmailRequestIsNull() {
        final var customer = mapper.toCustomer(Data.CUSTOMER, (UpdateCustomerEmailRequest) null);
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(new Customer(ID, Data.NAME, null, Data.USERNAME));
    }

    @Test
    void shouldMapToCustomerWhenCustomerAndUpdateCustomerEmailRequestAreValid() {
        final var customer = mapper.toCustomer(Data.CUSTOMER, new UpdateCustomerEmailRequest(ID, Data.NEW_EMAIL, Data.OTP));
        Assertions.assertThat(customer).usingRecursiveComparison().isEqualTo(new Customer(ID, Data.NAME, Data.NEW_EMAIL, Data.USERNAME));
    }

    @Test
    void shouldReturnNullWhenListCustomerRequestIsNull() {
        Assertions.assertThat(mapper.toCustomer(null)).isNull();
    }

    @Test
    void shouldMapToCustomerWhenListCustomerRequestIsValid() {
        final var customer = mapper.toCustomer(Data.LIST_CUSTOMER_REQUEST);
        Assertions.assertThat(customer).isNotNull();
        Assertions.assertThat(customer).hasAllNullFieldsOrPropertiesExcept("name", "email");
        Assertions.assertThat(customer.getName()).isEqualTo(Data.NAME);
        Assertions.assertThat(customer.getEmail()).isEqualTo(Data.EMAIL);
    }

    @Test
    void shouldReturnNullWhenCreateCustomerRequestToUserRequestIsNull() {
        Assertions.assertThat(mapper.toSaveUserRequest(null)).isNull();
    }

    @Test
    void shouldMapToUserRequestWhenCreateCustomerRequestIsValid() {
        final var saveUserRequest = mapper.toSaveUserRequest(Data.CREATE_CUSTOMER_REQUEST);
        Assertions.assertThat(saveUserRequest).isNotNull();
        Assertions.assertThat(saveUserRequest.email()).isEqualTo(Data.EMAIL);
        Assertions.assertThat(saveUserRequest.username()).isEqualTo(Data.USERNAME);
        Assertions.assertThat(saveUserRequest.password()).isEqualTo(Data.PASSWORD);
    }
}
