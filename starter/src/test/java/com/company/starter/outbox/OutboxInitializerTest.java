package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.ArrayList;

@DataMongoTest(properties = "outbox.enabled=true")
@Import({MongoTestConfiguration.class, OutboxInitializer.class})
class OutboxInitializerTest {
    @Autowired
    MongoTemplate mongoTemplate;

    @Autowired
    OutboxInitializer initializer;

    @BeforeEach
    void beforeEach() {
        mongoTemplate.indexOps(Outbox.class).dropAllIndexes();
    }

    @Test
    void shouldCreateIndexesWhenInitializing() {
        initializer.run(null);
        initializer.run(null);
        final var indexes = mongoTemplate.getCollection(mongoTemplate.getCollectionName(Outbox.class)).listIndexes().into(new ArrayList<Document>());
        Assertions.assertThat(indexes).anySatisfy(index -> {
            Assertions.assertThat(index.getString("name")).isEqualTo("outbox_unlocked");
            Assertions.assertThat(index.get("key", Document.class).keySet()).containsExactly("lockExpiration", "timestamp", "_id");
        });
        Assertions.assertThat(indexes).anySatisfy(index -> {
            Assertions.assertThat(index.getString("name")).isEqualTo("outbox_expired");
            Assertions.assertThat(index.get("key", Document.class).keySet()).containsExactly("timestamp", "_id", "lockExpiration");
        });
    }
}
