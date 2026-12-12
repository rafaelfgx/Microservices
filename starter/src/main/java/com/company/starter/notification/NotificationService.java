package com.company.starter.notification;

import com.company.starter.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@RequiredArgsConstructor
@Service
public class NotificationService {
    private final OutboxService outboxService;

    public void otp(final OtpEmailRequest request) {
        outboxService.save("notifications.email", request.recipient(), new EmailEvent("otp", request.recipient(), Map.of("otp", request.otp())));
    }
}
