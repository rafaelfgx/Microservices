package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.UUID;

@DataMongoTest
@TestPropertySource(properties = {
    "outbox.enabled=true",
    "outbox.delay=PT1S",
    "outbox.lock=PT2S",
    "outbox.limit=2",
    "outbox.attempts=3"
})
@EnableConfigurationProperties(OutboxProperties.class)
@Import({
    MongoTestConfiguration.class,
    OutboxSchedulerRepository.class
})
class OutboxSchedulerRepositoryTest {
    @Autowired
    MongoTemplate mongoTemplate;

    @Autowired
    OutboxSchedulerRepository outboxSchedulerRepository;

    @BeforeEach
    void beforeEach() {
        mongoTemplate.remove(new Query(), Outbox.class);
    }

    @Test
    void shouldReturnEmptyWhenMissing() {
        Assertions.assertThat(outboxSchedulerRepository.claim("id")).isEmpty();
    }

    @Test
    void shouldReturnNonEmptyWhenStatusPending() {
        mongoTemplate.save(new Outbox("topic", "key", "{}"));
        final var result = outboxSchedulerRepository.claim("id");
        Assertions.assertThat(result).hasSize(1);
        Assertions.assertThat(result.getFirst().getLockId()).isEqualTo("id");
        Assertions.assertThat(result.getFirst().getLockExpiration()).isNotNull();
        Assertions.assertThat(result.getFirst().getAttempts()).isEqualTo(1);
    }

    @Test
    void shouldReturnNonEmptyWhenLockExpired() {
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 0, "old", Instant.now().minusSeconds(7200)));
        final var result = outboxSchedulerRepository.claim("new");
        Assertions.assertThat(result).hasSize(1);
        Assertions.assertThat(result.getFirst().getLockId()).isEqualTo("new");
        Assertions.assertThat(result.getFirst().getAttempts()).isEqualTo(1);
    }

    @Test
    void shouldReturnEmptyWhenLocked() {
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 0, "old", Instant.now().plusSeconds(60)));
        Assertions.assertThat(outboxSchedulerRepository.claim("new")).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenAttemptsReachLimit() {
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 3, "old", Instant.now().minusSeconds(60)));
        Assertions.assertThat(outboxSchedulerRepository.claim("new")).isEmpty();
    }

    @Test
    void shouldKeepActiveLockWhenClaimingOtherOutboxes() {
        final var lockedOutbox = mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "locked", "key", "{}", 3, "old", Instant.now().plusSeconds(60)));
        mongoTemplate.save(new Outbox("claimable", "key", "{}"));
        final var result = outboxSchedulerRepository.claim("new");
        final var lockedResult = mongoTemplate.findById(lockedOutbox.getId(), Outbox.class);
        Assertions.assertThat(result).hasSize(1);
        Assertions.assertThat(lockedResult).isNotNull();
        Assertions.assertThat(lockedResult.getLockId()).isEqualTo("old");
        Assertions.assertThat(lockedResult.getAttempts()).isEqualTo(3);
    }

    @Test
    void shouldClaimDistinctOutboxesWhenLockIdsDiffer() {
        final var timestamp = Instant.now();
        final var firstId = UUID.randomUUID();
        final var secondId = UUID.randomUUID();
        final var thirdId = UUID.randomUUID();
        mongoTemplate.save(new Outbox(firstId, timestamp, "topic", "key", "{}", 0, null, null));
        mongoTemplate.save(new Outbox(secondId, timestamp.plusSeconds(1), "topic", "key", "{}", 0, null, null));
        mongoTemplate.save(new Outbox(thirdId, timestamp.plusSeconds(2), "topic", "key", "{}", 0, null, null));
        final var first = outboxSchedulerRepository.claim("a").stream().map(Outbox::getId).toList();
        final var second = outboxSchedulerRepository.claim("b").stream().map(Outbox::getId).toList();
        Assertions.assertThat(first).containsExactly(firstId, secondId);
        Assertions.assertThat(second).containsExactly(thirdId);
        Assertions.assertThat(outboxSchedulerRepository.claim("c")).isEmpty();
    }

    @Test
    void shouldReturnLimitedOutboxesInTimestampOrderWhenSomeAreLocked() {
        final var timestamp = Instant.now();
        final var firstId = UUID.randomUUID();
        final var secondId = UUID.randomUUID();
        mongoTemplate.save(new Outbox(UUID.randomUUID(), timestamp, "topic", "key", "{}", 0, "old", Instant.now().plusSeconds(60)));
        mongoTemplate.save(new Outbox(secondId, timestamp.plusSeconds(2), "topic", "key", "{}", 0, null, null));
        mongoTemplate.save(new Outbox(firstId, timestamp.plusSeconds(1), "topic", "key", "{}", 0, null, null));
        mongoTemplate.save(new Outbox(UUID.randomUUID(), timestamp.plusSeconds(3), "topic", "key", "{}", 0, null, null));
        final var result = outboxSchedulerRepository.claim("new");
        Assertions.assertThat(result).extracting(Outbox::getId).containsExactly(firstId, secondId);
        Assertions.assertThat(result).allMatch(outbox -> outbox.getLockId().equals("new") && outbox.getLockExpiration() != null);
    }

    @Test
    void shouldIncrementAttemptsWhenClaimingOutboxAgainAfterLockExpires() {
        final var outbox = mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 1, "old", Instant.now().minusSeconds(1)));
        final var firstClaim = outboxSchedulerRepository.claim("first");
        mongoTemplate.updateFirst(
            Query.query(Criteria.where("_id").is(outbox.getId())),
            new Update().set("lockExpiration", Instant.EPOCH),
            Outbox.class);

        final var secondClaim = outboxSchedulerRepository.claim("second");

        Assertions.assertThat(firstClaim).hasSize(1);
        Assertions.assertThat(secondClaim).hasSize(1);
        Assertions.assertThat(secondClaim.getFirst().getLockId()).isEqualTo("second");
        Assertions.assertThat(secondClaim.getFirst().getAttempts()).isEqualTo(3);
    }
}
