package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.UpdateCustomerEmailOtpRequest;
import com.company.customerservice.shared.Error;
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
public class UpdateCustomerEmailOtpHandler implements RequestResponseHandler<UpdateCustomerEmailOtpRequest, ResponseEntity<Void>> {
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;
    private final OtpService otpService;
    private final NotificationService notificationService;

    @Transactional
    @Override
    public ResponseEntity<Void> handle(final UpdateCustomerEmailOtpRequest request) {
        if (!customerRepository.existsById(request.id())) throw Error.CUSTOMER_NOT_FOUND.exception();

        final var emailTaken = customerRepository
            .findByEmail(request.email())
            .map(customer -> authAmbassador.get(customer.getId()).getBody())
            .filter(UserResponse::emailVerified)
            .isPresent();

        if (emailTaken) throw Error.EMAIL_ALREADY_EXISTS.exception();

        final var otp = otpService.generate(new GenerateOtpRequest(OtpType.CUSTOMER_UPDATE_EMAIL.name(), request.id() + ":" + request.email()));
        notificationService.otp(new OtpEmailRequest(request.email(), otp));

        return ResponseEntity.noContent().build();
    }
}
