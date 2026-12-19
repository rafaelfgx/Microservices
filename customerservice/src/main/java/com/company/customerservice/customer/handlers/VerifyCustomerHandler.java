package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.VerifyCustomerRequest;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.exception.ApplicationException;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.otp.OtpError;
import com.company.starter.otp.OtpService;
import com.company.starter.otp.ValidateOtpRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class VerifyCustomerHandler implements RequestResponseHandler<VerifyCustomerRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;
    private final OtpService otpService;

    @Transactional(noRollbackFor = ApplicationException.class)
    @Override
    public ResponseEntity<Void> handle(final VerifyCustomerRequest request) {
        final var customer = customerRepository.findById(request.id()).orElseThrow(OtpError.INVALID_OTP::exception);
        otpService.validate(new ValidateOtpRequest(OtpType.CUSTOMER_VERIFY.name(), customer.getEmail(), request.otp()));
        authAmbassador.verify(customer.getId());
        return ResponseEntity.noContent().build();
    }
}
