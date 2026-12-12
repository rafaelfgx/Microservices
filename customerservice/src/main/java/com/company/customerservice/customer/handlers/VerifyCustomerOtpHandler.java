package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.domains.Customer;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.VerifyCustomerOtpRequest;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.clients.auth.dtos.UserResponse;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.notification.NotificationService;
import com.company.starter.notification.OtpEmailRequest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Component
public class VerifyCustomerOtpHandler implements RequestResponseHandler<VerifyCustomerOtpRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;
    private final OtpService otpService;
    private final NotificationService notificationService;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final VerifyCustomerOtpRequest request) {
        final var customer = customerRepository.findById(request.id());
        if (customer.isEmpty()) return ResponseEntity.noContent().build();
        final var user = customer.map(Customer::getId).map(authAmbassador::get).map(ResponseEntity::getBody);
        if (user.filter(UserResponse::emailVerified).isPresent()) return ResponseEntity.noContent().build();
        final var otp = otpService.generate(new GenerateOtpRequest(OtpType.CUSTOMER_VERIFY.name(), customer.get().getEmail()));
        notificationService.otp(new OtpEmailRequest(customer.get().getEmail(), otp));
        return ResponseEntity.noContent().build();
    }
}
