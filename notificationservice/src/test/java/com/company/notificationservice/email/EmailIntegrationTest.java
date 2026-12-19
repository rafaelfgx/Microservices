package com.company.notificationservice.email;

import com.company.notificationservice.shared.Data;
import com.company.notificationservice.shared.MailTestConfiguration;
import com.company.notificationservice.shared.SpringBootTestConfiguration;
import com.company.starter.outbox.OutboxService;
import org.assertj.core.api.Assertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.GenericContainer;
import tools.jackson.databind.JsonNode;

import java.time.Duration;

@Import(SpringBootTestConfiguration.class)
@SpringBootTest(properties = {"outbox.enabled=true", "outbox.delay=PT1S"})
class EmailIntegrationTest {
    @Autowired
    OutboxService outboxService;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    GenericContainer<?> mailContainer;

    @BeforeEach
    void beforeEach() {
        mailpit().delete().uri("/messages").retrieve().toBodilessEntity();
    }

    @Test
    void shouldSendEmailWhenEmailEventIsPublishedThroughOutbox() {
        transactionTemplate.executeWithoutResult(_ -> outboxService.save("notifications.email", Data.EMAIL_RECIPIENT, Data.EMAIL_EVENT));
        final var messages = Awaitility.waitAtMost(Duration.ofMinutes(1)).until(this::messages, result -> result.path("total").asInt() == 1);
        Assertions.assertThat(messages.at("/messages/0/From/Address").asString()).isEqualTo(Data.EMAIL_SENDER);
        Assertions.assertThat(messages.at("/messages/0/To/0/Address").asString()).isEqualTo(Data.EMAIL_RECIPIENT);
        Assertions.assertThat(messages.at("/messages/0/Subject").asString()).isEqualTo(Data.EMAIL_SUBJECT);
        Assertions.assertThat(messages.at("/messages/0/Snippet").asString()).contains(Data.EMAIL_OTP);
    }

    private JsonNode messages() {
        return mailpit().get().uri("/messages").retrieve().body(JsonNode.class);
    }

    private RestClient mailpit() {
        return RestClient.create("http://" + mailContainer.getHost() + ":" + mailContainer.getMappedPort(MailTestConfiguration.API_PORT) + "/api/v1");
    }
}
