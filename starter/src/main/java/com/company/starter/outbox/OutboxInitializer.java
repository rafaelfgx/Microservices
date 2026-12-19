package com.company.starter.outbox;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.stereotype.Component;

@ConditionalOnProperty("outbox.enabled")
@RequiredArgsConstructor
@Component
public class OutboxInitializer implements ApplicationRunner {
    private final MongoTemplate mongoTemplate;

    @Override
    public void run(final @NonNull ApplicationArguments arguments) {
        final var operations = mongoTemplate.indexOps(Outbox.class);
        operations.createIndex(new Index().on("lockExpiration", Sort.Direction.ASC).on("timestamp", Sort.Direction.ASC).on("_id", Sort.Direction.ASC).named("outbox_unlocked"));
        operations.createIndex(new Index().on("timestamp", Sort.Direction.ASC).on("_id", Sort.Direction.ASC).on("lockExpiration", Sort.Direction.ASC).named("outbox_expired"));
    }
}
