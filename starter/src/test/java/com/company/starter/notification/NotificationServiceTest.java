package com.company.starter.notification;

import com.company.starter.outbox.OutboxService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;

class NotificationServiceTest {
    private final OutboxService outboxService = Mockito.mock();

    @Test
    void shouldSaveEmailEventWhenSendingOtp() {
        new NotificationService(outboxService).otp(new OtpEmailRequest("user@mail.com", "123456"));

        Mockito.verify(outboxService).save("notifications.email", "user@mail.com", new EmailEvent("otp", "user@mail.com", Map.of("otp", "123456")));
    }
}
