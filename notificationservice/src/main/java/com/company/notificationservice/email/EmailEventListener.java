package com.company.notificationservice.email;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class EmailEventListener {
    private final EmailService emailService;

    @KafkaListener(topics = "notifications.email")
    public void listen(@Payload @Valid final EmailEvent event) {
        emailService.send(event);
    }
}
