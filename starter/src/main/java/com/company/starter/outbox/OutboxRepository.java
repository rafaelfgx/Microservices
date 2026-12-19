package com.company.starter.outbox;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

@ConditionalOnProperty("outbox.enabled")
public interface OutboxRepository extends MongoRepository<Outbox, UUID> {
    Page<Outbox> findByTopic(final String topic, final Pageable pageable);

    Page<Outbox> findByKey(final String key, final Pageable pageable);

    Page<Outbox> findByAttemptsGreaterThanEqual(final int attempts, final Pageable pageable);
}
