package com.company.paymentservice.payment.handlers;

import com.company.paymentservice.payment.PaymentRepository;
import com.company.paymentservice.payment.requests.ListPaymentByStatusRequest;
import com.company.paymentservice.payment.responses.PaymentResponse;
import com.company.starter.mediator.RequestResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public class ListPaymentByStatusHandler implements RequestResponseHandler<ListPaymentByStatusRequest, ResponseEntity<Page<PaymentResponse>>> {
    private final PaymentRepository paymentRepository;

    @Override
    public ResponseEntity<Page<PaymentResponse>> handle(final ListPaymentByStatusRequest request) {
        return ResponseEntity.of(Optional.of(paymentRepository.findByStatus(request.status(), request.pageable(), PaymentResponse.class)).filter(Page::hasContent));
    }
}
