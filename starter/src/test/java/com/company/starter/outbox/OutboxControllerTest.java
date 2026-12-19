package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.UUID;

@DataMongoTest(properties = "outbox.enabled=true")
@Import({MongoTestConfiguration.class, OutboxController.class})
class OutboxControllerTest {
    @Autowired
    MongoTemplate mongoTemplate;

    @Autowired
    OutboxController outboxController;

    MockMvcTester mvc;

    @BeforeEach
    void beforeEach() {
        mvc = MockMvcTester.create(MockMvcBuilders.standaloneSetup(outboxController).setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver()).build());
        mongoTemplate.remove(new Query(), Outbox.class);
    }

    @Test
    void shouldReturnPageWhenListing() {
        mongoTemplate.save(new Outbox("topic", "key", "{}"));
        mongoTemplate.save(new Outbox("topic", "key", "{}"));
        final var result = mvc.get().uri("/outbox?page=0&size=1").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.content.length()").isEqualTo(1);
        Assertions.assertThat(result).bodyJson().extractingPath("$.totalElements").isEqualTo(2);
    }

    @Test
    void shouldReturnOutboxWhenGetting() {
        final var outbox = mongoTemplate.save(new Outbox("topic", "key", "{}"));
        Assertions.assertThat(mvc.get().uri("/outbox/{id}", outbox.getId()).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.topic").isEqualTo("topic");
    }

    @Test
    void shouldReturnNotFoundWhenIdDoesNotExist() {
        Assertions.assertThat(mvc.get().uri("/outbox/{id}", UUID.randomUUID()).exchange()).hasStatus(HttpStatus.NOT_FOUND);
    }

    @ParameterizedTest
    @CsvSource({"topics,topic1", "keys,key1"})
    void shouldReturnPageWhenListingByTopicOrKey(final String path, final String value) {
        mongoTemplate.save(new Outbox("topic1", "key1", "{}"));
        mongoTemplate.save(new Outbox("topic2", "key2", "{}"));
        Assertions.assertThat(mvc.get().uri("/outbox/{path}/{value}", path, value).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.content.length()").isEqualTo(1);
    }

    @Test
    void shouldReturnPageWhenListingByAttempts() {
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 1, null, null));
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 3, null, null));
        mongoTemplate.save(new Outbox(UUID.randomUUID(), Instant.now(), "topic", "key", "{}", 5, null, null));
        Assertions.assertThat(mvc.get().uri("/outbox/attempts/{attempts}", 3).exchange()).hasStatus(HttpStatus.OK).bodyJson().extractingPath("$.content.length()").isEqualTo(2);
    }

    @Test
    void shouldRemoveOutboxWhenDeleting() {
        final var outbox = mongoTemplate.save(new Outbox("topic", "key", "{}"));
        Assertions.assertThat(mvc.delete().uri("/outbox/{id}", outbox.getId()).exchange()).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongoTemplate.findAll(Outbox.class)).isEmpty();
    }

    @Test
    void shouldReturnNoContentWhenDeletingMissingId() {
        Assertions.assertThat(mvc.delete().uri("/outbox/{id}", UUID.randomUUID()).exchange()).hasStatus(HttpStatus.NO_CONTENT);
    }

    @Test
    void shouldSaveOutboxWhenCreating() {
        final var result = mvc.post().uri("/outbox").contentType(MediaType.APPLICATION_JSON).content("{\"topic\":\"topic\",\"key\":\"key\",\"data\":\"{}\"}").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK);
        Assertions.assertThat(mongoTemplate.findAll(Outbox.class)).hasSize(1);
    }

    @Test
    void shouldReturnBadRequestWhenInvalid() {
        final var result = mvc.post().uri("/outbox").contentType(MediaType.APPLICATION_JSON).content("{}").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
        Assertions.assertThat(mongoTemplate.findAll(Outbox.class)).isEmpty();
    }
}
