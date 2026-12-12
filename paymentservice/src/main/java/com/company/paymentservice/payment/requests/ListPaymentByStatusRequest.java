package com.company.paymentservice.payment.requests;

import com.company.paymentservice.payment.domains.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;

public record ListPaymentByStatusRequest(@NotNull PaymentStatus status, @NotNull Pageable pageable) {
}
