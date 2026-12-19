package com.company.paymentservice.payment.handlers;

import com.company.paymentservice.payment.PaymentMapper;
import com.company.paymentservice.payment.PaymentRepository;
import com.company.paymentservice.payment.events.OrderCreatedEvent;
import com.company.starter.mediator.RequestHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class OrderCreatedEventHandler implements RequestHandler<OrderCreatedEvent> {
    private final PaymentMapper paymentMapper;
    private final PaymentRepository paymentRepository;

    @KafkaListener(topics = "orders.created")
    @Override
    public void handle(@Payload @Valid final OrderCreatedEvent event) {
        if (paymentRepository.existsByOrderId(event.id())) return;
        paymentRepository.save(paymentMapper.toPayment(event));
    }
}
