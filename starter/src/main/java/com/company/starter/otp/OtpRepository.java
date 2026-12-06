package com.company.starter.otp;

import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Repository
public class OtpRepository {
    private final MongoTemplate mongoTemplate;

    public void upsert(final String type, final String key, final String hash, final int attempts) {
        final var timestamp = Instant.now();
        final var replace = new Update().set("timestamp", timestamp).set("hash", hash);
        final var insert = new Update().setOnInsert("_id", UUID.randomUUID()).setOnInsert("timestamp", timestamp).setOnInsert("hash", hash).setOnInsert("attempts", 0);
        mongoTemplate.updateFirst(query(type, key).addCriteria(Criteria.where("attempts").lt(attempts)), replace, Otp.class);
        mongoTemplate.upsert(query(type, key), insert, Otp.class);
    }

    public Optional<Otp> consume(final String type, final String key, final Instant oldest, final int attempts) {
        final var query = query(type, key).addCriteria(Criteria.where("timestamp").gt(oldest).and("attempts").lt(attempts));
        return Optional.ofNullable(mongoTemplate.findAndModify(query, new Update().inc("attempts", 1), Otp.class));
    }

    public boolean delete(final UUID id) {
        return mongoTemplate.remove(Query.query(Criteria.where("_id").is(id)), Otp.class).getDeletedCount() > 0;
    }

    private Query query(final String type, final String key) {
        return Query.query(Criteria.where("type").is(type).and("key").is(key));
    }
}
