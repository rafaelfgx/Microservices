package com.company.customerservice.customer;

import com.company.customerservice.customer.domains.Customer;
import com.company.customerservice.customer.requests.ListCustomerRequest;
import com.company.customerservice.customer.responses.CustomerResponse;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.ExampleMatcher;
import org.springframework.data.domain.Page;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends MongoRepository<Customer, UUID> {
    ExampleMatcher matcher = ExampleMatcher.matching().withStringMatcher(ExampleMatcher.StringMatcher.CONTAINING).withIgnoreCase();
    CustomerMapper mapper = Mappers.getMapper(CustomerMapper.class);

    List<Customer> findByEmailOrUsername(final String email, final String username);

    Optional<Customer> findByEmail(final String email);

    <T> Optional<T> findById(final UUID id, final Class<T> type);

    default Page<CustomerResponse> findBy(final ListCustomerRequest request) {
        return findBy(Example.of(mapper.toCustomer(request), matcher), query -> query.as(CustomerResponse.class).page(request.pageable()));
    }
}
