package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.requests.VerifyCustomerOtpRequest;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class VerifyCustomerOtpHandler implements RequestResponseHandler<VerifyCustomerOtpRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final OtpService otpService;

    @Override
    public ResponseEntity<Void> handle(final VerifyCustomerOtpRequest request) {
        if (customerRepository.existsById(request.id())) {
            final var otp = otpService.generate(new GenerateOtpRequest("CUSTOMER_VERIFICATION", request.id().toString()));
        }

        return ResponseEntity.noContent().build();
    }
}
