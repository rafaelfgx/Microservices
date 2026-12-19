package com.company.orderservice.order.handlers;

import com.company.orderservice.order.OrderRepository;
import com.company.orderservice.order.events.PaymentCanceledEvent;
import com.company.starter.mediator.RequestHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class PaymentCanceledEventHandler implements RequestHandler<PaymentCanceledEvent> {
    private final OrderRepository orderRepository;

    @KafkaListener(topics = "payments.canceled")
    @Override
    public void handle(@Payload @Valid final PaymentCanceledEvent event) {
        orderRepository.findById(event.orderId()).ifPresent(order -> orderRepository.save(order.cancel()));
    }
}
