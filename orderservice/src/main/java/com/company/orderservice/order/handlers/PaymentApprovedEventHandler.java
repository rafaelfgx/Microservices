package com.company.orderservice.order.handlers;

import com.company.orderservice.order.OrderRepository;
import com.company.orderservice.order.events.PaymentApprovedEvent;
import com.company.starter.mediator.RequestHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class PaymentApprovedEventHandler implements RequestHandler<PaymentApprovedEvent> {
    private final OrderRepository orderRepository;

    @KafkaListener(topics = "payments.approved")
    @Override
    public void handle(@Payload @Valid final PaymentApprovedEvent event) {
        orderRepository.findById(event.orderId()).ifPresent(order -> orderRepository.save(order.complete()));
    }
}
