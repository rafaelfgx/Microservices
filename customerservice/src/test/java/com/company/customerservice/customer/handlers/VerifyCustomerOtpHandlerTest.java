package com.company.customerservice.customer.handlers;

import com.company.customerservice.customer.CustomerRepository;
import com.company.customerservice.customer.requests.VerifyCustomerOtpRequest;
import com.company.customerservice.shared.Data;
import com.company.starter.otp.GenerateOtpRequest;
import com.company.starter.otp.OtpService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

class VerifyCustomerOtpHandlerTest {
    private final CustomerRepository customerRepository = Mockito.mock();
    private final OtpService otpService = Mockito.mock();
    private final VerifyCustomerOtpHandler handler = new VerifyCustomerOtpHandler(customerRepository, otpService);
    private final VerifyCustomerOtpRequest request = new VerifyCustomerOtpRequest(UUID.fromString(Data.ID));

    @Test
    void shouldGenerateOtpWhenCustomerExists() {
        Mockito.when(customerRepository.findById(request.id())).thenReturn(Optional.of(Data.CUSTOMER));
        Assertions.assertThat(handler.handle(request).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        Mockito.verify(otpService).generate(new GenerateOtpRequest("CUSTOMER_VERIFICATION", Data.EMAIL));
    }

    @Test
    void shouldNotGenerateOtpWhenCustomerDoesNotExist() {
        Mockito.when(customerRepository.findById(request.id())).thenReturn(Optional.empty());
        Assertions.assertThat(handler.handle(request).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        Mockito.verifyNoInteractions(otpService);
    }

    @Test
    void shouldPropagateOtpGenerationFailure() {
        Mockito.when(customerRepository.findById(request.id())).thenReturn(Optional.of(Data.CUSTOMER));
        final var failure = new IllegalStateException("OTP generation failed");
        Mockito.when(otpService.generate(new GenerateOtpRequest("CUSTOMER_VERIFICATION", Data.EMAIL))).thenThrow(failure);
        Assertions.assertThatThrownBy(() -> handler.handle(request)).isSameAs(failure);
    }
}
