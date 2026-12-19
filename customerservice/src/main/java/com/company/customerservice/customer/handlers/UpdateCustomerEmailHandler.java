package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerMapper;
import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.UpdateCustomerEmailRequest;
import com.company.customerservice.shared.Error;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.clients.auth.dtos.UpdateEmailRequest;
import com.company.starter.exception.ApplicationException;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.otp.OtpService;
import com.company.starter.otp.ValidateOtpRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class UpdateCustomerEmailHandler implements RequestResponseHandler<UpdateCustomerEmailRequest, ResponseEntity<Void>> {
    private final CustomerMapper customerMapper;
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;
    private final OtpService otpService;

    @Transactional(noRollbackFor = ApplicationException.class)
    @Override
    public ResponseEntity<Void> handle(final UpdateCustomerEmailRequest request) {
        final var customer = customerRepository.findById(request.id()).orElseThrow(Error.CUSTOMER_NOT_FOUND::exception);
        otpService.validate(new ValidateOtpRequest(OtpType.CUSTOMER_UPDATE_EMAIL.name(), request.id() + ":" + request.email(), request.otp()));
        authAmbassador.updateEmail(customer.getId(), new UpdateEmailRequest(request.email()));
        customerRepository.findByEmail(request.email()).filter(holder -> !authAmbassador.exists(holder.getId())).ifPresent(customerRepository::delete);
        customerRepository.save(customerMapper.toCustomer(customer, request));
        return ResponseEntity.noContent().build();
    }
}
