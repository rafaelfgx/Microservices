package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.requests.DeleteCustomerRequest;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class DeleteCustomerHandler implements RequestResponseHandler<DeleteCustomerRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final DeleteCustomerRequest request) {
        authAmbassador.delete(request.id());
        customerRepository.deleteById(request.id());
        return ResponseEntity.noContent().build();
    }
}
