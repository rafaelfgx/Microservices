package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.time.Instant;
import java.util.UUID;

@DataMongoTest(properties = "outbox.enabled=true")
@Import(MongoTestConfiguration.class)
class OutboxRepositoryTest {
    @Autowired
    MongoTemplate mongoTemplate;

    @Autowired
    OutboxRepository outboxRepository;

    @BeforeEach
    void beforeEach() {
        mongoTemplate.remove(new Query(), Outbox.class);
        mongoTemplate.save(new Outbox("topic1", "key1", "{}"));
        mongoTemplate.save(new Outbox("topic1", "key2", "{}"));
        mongoTemplate.save(new Outbox("topic2", "key1", "{}"));
    }

    @Test
    void shouldReturnOutboxesWhenTopicMatches() {
        final var page = outboxRepository.findByTopic("topic1", PageRequest.of(0, 1));
        Assertions.assertThat(page.getTotalElements()).isEqualTo(2);
        Assertions.assertThat(page.getContent()).hasSize(1);
        Assertions.assertThat(outboxRepository.findByTopic("missing", Pageable.unpaged())).isEmpty();
    }

    @Test
    void shouldReturnOutboxesWhenKeyMatches() {
        final var page = outboxRepository.findByKey("key1", PageRequest.of(0, 1));
        Assertions.assertThat(page.getTotalElements()).isEqualTo(2);
        Assertions.assertThat(page.getContent()).hasSize(1);
        Assertions.assertThat(outboxRepository.findByKey("missing", Pageable.unpaged())).isEmpty();
    }

    @Test
    void shouldReturnOutboxesWhenAttemptsAreGreaterThanOrEqual() {
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 3, null, null));
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 5, null, null));
        Assertions.assertThat(outboxRepository.findByAttemptsGreaterThanEqual(3, Pageable.unpaged()).getTotalElements()).isEqualTo(2);
        Assertions.assertThat(outboxRepository.findByAttemptsGreaterThanEqual(4, Pageable.unpaged()).getTotalElements()).isEqualTo(1);
        Assertions.assertThat(outboxRepository.findByAttemptsGreaterThanEqual(3, PageRequest.of(0, 1)).getContent()).hasSize(1);
        Assertions.assertThat(outboxRepository.findByAttemptsGreaterThanEqual(6, Pageable.unpaged())).isEmpty();
    }
}
