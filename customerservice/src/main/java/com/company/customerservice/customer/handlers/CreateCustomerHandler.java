package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerMapper;
import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.domains.OtpType;
import com.company.customerservice.customer.requests.CreateCustomerRequest;
import com.company.starter.clients.auth.AuthAmbassador;
import com.company.starter.mediator.RequestResponseHandler;
import com.company.starter.notification.NotificationService;
import com.company.starter.notification.OtpEmailRequest;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@RequiredArgsConstructor
@Component
public class CreateCustomerHandler implements RequestResponseHandler<CreateCustomerRequest, ResponseEntity<UUID>> {
    private final CustomerMapper customerMapper;
    private final CustomerRepository customerRepository;
    private final AuthAmbassador authAmbassador;
    private final OtpService otpService;
    private final NotificationService notificationService;

    @Transactional
    @Override
    public ResponseEntity<UUID> handle(final CreateCustomerRequest request) {
        final var id = authAmbassador.save(customerMapper.toSaveUserRequest(request)).getBody();
        customerRepository.findByEmailOrUsername(request.email(), request.username()).stream().filter(customer -> !authAmbassador.exists(customer.getId())).forEach(customerRepository::delete);
        final var customer = customerRepository.save(customerMapper.toCustomer(request, id));
        final var otp = otpService.generate(new GenerateOtpRequest(OtpType.CUSTOMER_VERIFY.name(), customer.getEmail()));
        notificationService.otp(new OtpEmailRequest(customer.getEmail(), otp));
        return ResponseEntity.status(HttpStatus.CREATED).body(customer.getId());
    }
}
