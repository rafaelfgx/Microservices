package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.responses.CustomerResponse;
import com.company.starter.mediator.IdRequest;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class GetCustomerHandler implements RequestResponseHandler<IdRequest, ResponseEntity<CustomerResponse>> {
    private final CustomerRepository customerRepository;

    @Override
    public ResponseEntity<CustomerResponse> handle(final IdRequest request) {
        return ResponseEntity.of(customerRepository.findById(request.id(), CustomerResponse.class));
    }
}
