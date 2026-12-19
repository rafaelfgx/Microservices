package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@DataMongoTest
@TestPropertySource(properties = {
    "outbox.enabled=true",
    "outbox.delay=PT1S",
    "outbox.lock=PT1S",
    "outbox.limit=5",
    "outbox.attempts=3"
})
@EnableConfigurationProperties(OutboxProperties.class)
@Import({
    MongoTestConfiguration.class,
    OutboxSchedulerRepository.class,
    OutboxScheduler.class
})
class OutboxSchedulerTest {
    @MockitoBean
    KafkaTemplate<String, String> kafkaTemplate;

    @MockitoSpyBean
    OutboxSchedulerRepository outboxSchedulerRepository;

    @Autowired
    MongoTemplate mongoTemplate;

    @Autowired
    OutboxScheduler outboxScheduler;

    @BeforeEach
    void beforeEach() {
        mongoTemplate.remove(new Query(), Outbox.class);
    }

    @Test
    void shouldRemoveOutboxWhenHandleSucceeds() {
        Mockito.when(kafkaTemplate.send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.completedFuture(null));
        mongoTemplate.save(new Outbox("topic", "key", "{}"));
        outboxScheduler.schedule();
        Mockito.verify(kafkaTemplate).send("topic", "key", "{}");
        Assertions.assertThat(mongoTemplate.count(new Query(), Outbox.class)).isEqualTo(0);
    }

    @Test
    void shouldRemoveSentAndKeepFailedOutboxLockedWhenBatchPartiallySucceeds() {
        Mockito.when(kafkaTemplate.send(Mockito.eq("success"), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.completedFuture(null));
        Mockito.when(kafkaTemplate.send(Mockito.eq("failure"), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.failedFuture(new RuntimeException("send error")));
        final var success = mongoTemplate.save(new Outbox("success", "key", "{}"));
        final var failure = mongoTemplate.save(new Outbox("failure", "key", "{}"));
        outboxScheduler.schedule();
        Assertions.assertThat(mongoTemplate.findById(success.getId(), Outbox.class)).isNull();
        assertClaimed(failure, 1);
        Assertions.assertThat(mongoTemplate.count(new Query(), Outbox.class)).isEqualTo(1);
    }

    @Test
    void shouldKeepOutboxClaimedWhenSendTimesOut() {
        Mockito.when(kafkaTemplate.send(Mockito.eq("pending"), Mockito.anyString(), Mockito.anyString())).thenReturn(new CompletableFuture<>());
        Mockito.when(kafkaTemplate.send(Mockito.eq("success"), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.completedFuture(null));
        final var pending = mongoTemplate.save(new Outbox("pending", "key", "{}"));
        final var success = mongoTemplate.save(new Outbox("success", "key", "{}"));
        outboxScheduler.schedule();
        Assertions.assertThat(mongoTemplate.findById(success.getId(), Outbox.class)).isNull();
        assertClaimed(pending, 1);
    }

    @Test
    void shouldKeepOutboxClaimedWhenHandleFails() {
        Mockito.when(kafkaTemplate.send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.failedFuture(new RuntimeException()));
        final var outbox = mongoTemplate.save(new Outbox("topic", "key", "{}"));
        outboxScheduler.schedule();
        assertClaimed(outbox, 1);
    }

    @Test
    void shouldClaimOutboxAgainWhenLockExpires() {
        Mockito.when(kafkaTemplate.send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.failedFuture(new RuntimeException()));
        final var outbox = mongoTemplate.save(new Outbox("topic", "key", "{}"));
        outboxScheduler.schedule();
        mongoTemplate.updateFirst(Query.query(Criteria.where("_id").is(outbox.getId())), new Update().set("lockExpiration", Instant.EPOCH), Outbox.class);
        outboxScheduler.schedule();
        assertClaimed(outbox, 2);
        Mockito.verify(kafkaTemplate, Mockito.times(2)).send("topic", "key", "{}");
    }

    @Test
    void shouldSkipOutboxWhenWaitingForRetry() {
        Mockito.when(kafkaTemplate.send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenReturn(CompletableFuture.completedFuture(null));
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 1, null, Instant.now().plusSeconds(60)));
        outboxScheduler.schedule();
        Mockito.verifyNoInteractions(kafkaTemplate);
        Assertions.assertThat(mongoTemplate.count(new Query(), Outbox.class)).isEqualTo(1);
    }

    @Test
    void shouldHandleExceptionWhenClaimFails() {
        Mockito.doThrow(new RuntimeException("claim error")).when(outboxSchedulerRepository).claim(Mockito.anyString());
        mongoTemplate.save(new Outbox("topic", "key", "{}"));
        Assertions.assertThatCode(outboxScheduler::schedule).doesNotThrowAnyException();
        Mockito.verify(kafkaTemplate, Mockito.never()).send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString());
        Assertions.assertThat(mongoTemplate.count(new Query(), Outbox.class)).isEqualTo(1);
    }

    @Test
    void shouldHandleExceptionWhenKafkaSendFailsSynchronously() {
        Mockito.when(kafkaTemplate.send(Mockito.anyString(), Mockito.anyString(), Mockito.anyString())).thenThrow(new RuntimeException("send error"));
        final var outbox = mongoTemplate.save(new Outbox("topic", "key", "{}"));
        Assertions.assertThatCode(outboxScheduler::schedule).doesNotThrowAnyException();
        assertClaimed(outbox, 1);
    }

    private void assertClaimed(final Outbox outbox, final int attempts) {
        Assertions.assertThat(mongoTemplate.findById(outbox.getId(), Outbox.class)).isNotNull().satisfies(result -> {
            Assertions.assertThat(result.getAttempts()).isEqualTo(attempts);
            Assertions.assertThat(result.getLockId()).isNotNull();
            Assertions.assertThat(result.getLockExpiration()).isNotNull();
        });
    }
}
