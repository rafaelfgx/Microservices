package com.company.orderservice.order.requests;

import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public record ListOrderByCustomerIdRequest(@NotNull UUID customerId, @NotNull Pageable pageable) {
}
