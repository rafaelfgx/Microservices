package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.mediator.IdRequest;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class DeleteCustomerHandler implements RequestResponseHandler<IdRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;

    @Override
    public ResponseEntity<Void> handle(final IdRequest request) {
        authAmbassador.delete(request.id());
        customerRepository.deleteById(request.id());
        return ResponseEntity.noContent().build();
    }
}
