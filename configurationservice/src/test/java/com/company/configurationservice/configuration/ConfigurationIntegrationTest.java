package com.company.configurationservice.configuration;

import com.company.configurationservice.shared.Data;
import com.company.configurationservice.shared.SpringBootTestConfiguration;
import com.company.starter.configuration.ConfigurationEvent;
import com.company.starter.configuration.ConfigurationService;
import org.assertj.core.api.Assertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.containers.GenericContainer;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.HashSet;
import java.util.List;

@AutoConfigureMockMvc(addFilters = false)
@Import(SpringBootTestConfiguration.class)
@SpringBootTest
class ConfigurationIntegrationTest {
    @Autowired
    MockMvcTester mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    MongoTemplate mongo;

    @Autowired
    ConfigurationService configurationService;

    @Autowired
    StringRedisTemplate redis;

    @Autowired
    @Qualifier("redisContainer")
    GenericContainer<?> redisContainer;

    @BeforeEach
    void beforeEach() {
        mongo.getCollectionNames().forEach(collection -> mongo.remove(new Query(), collection));
        assertConfigurationsWerePublished();
    }

    @Test
    void shouldReturnNotFoundWhenNoConfigurationsExist() {
        final var result = mvc.get().uri("/configurations").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenConfigurationsExist() {
        mongo.save(Data.CONFIGURATION);
        final var result = mvc.get().uri("/configurations").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isEqualTo(json.writeValueAsString(List.of(Data.CONFIGURATION_RESPONSE)), JsonCompareMode.STRICT);
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.NON_EXISTENT_ID, Data.ID})
    void shouldReturnNotFoundWhenConfigurationDoesNotExist(final String id) {
        final var result = mvc.get().uri("/configurations/{id}", id).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenConfigurationExists() {
        mongo.save(Data.CONFIGURATION);
        final var result = mvc.get().uri("/configurations/{id}", Data.ID).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isEqualTo(json.writeValueAsString(Data.CONFIGURATION_RESPONSE), JsonCompareMode.STRICT);
    }

    @Test
    void shouldReturnNotFoundWhenNoGroupsExist() {
        mongo.save(Data.CONFIGURATION_WITHOUT_GROUP);
        final var result = mvc.get().uri("/configurations/groups").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOkWhenGroupsExist() {
        mongo.save(Data.CONFIGURATION);
        mongo.save(Data.CONFIGURATION_IN_ANOTHER_GROUP);
        final var result = mvc.get().uri("/configurations/groups").exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isEqualTo(json.writeValueAsString(List.of(Data.GROUP, Data.UPDATED_GROUP)), JsonCompareMode.STRICT);
    }

    @Test
    void shouldReturnNotFoundWhenNoConfigurationsExistInGroup() {
        mongo.save(Data.CONFIGURATION_IN_ANOTHER_GROUP);
        final var result = mvc.get().uri("/configurations/groups/{group}", Data.GROUP).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnOnlyGroupConfigurationsWhenListingByGroup() {
        mongo.save(Data.CONFIGURATION);
        mongo.save(Data.CONFIGURATION_IN_ANOTHER_GROUP);
        final var result = mvc.get().uri("/configurations/groups/{group}", Data.GROUP).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isEqualTo(json.writeValueAsString(List.of(Data.CONFIGURATION_RESPONSE)), JsonCompareMode.STRICT);
    }

    @Test
    void shouldReturnCreatedWhenCreatingConfiguration() {
        final var result = mvc.post().uri("/configurations").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.CREATE_CONFIGURATION_REQUEST)).exchange();
        final var savedConfiguration = mongo.findById(Data.ID, Configuration.class);
        Assertions.assertThat(result).hasStatus(HttpStatus.CREATED);
        Assertions.assertThat(savedConfiguration).usingRecursiveComparison().isEqualTo(Data.CONFIGURATION);
        assertConfigurationsWerePublished();
    }

    @Test
    void shouldReturnNoContentWhenUpdatingConfiguration() {
        mongo.save(Data.CONFIGURATION);
        final var result = mvc.put().uri("/configurations/{id}", Data.ID).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Data.UPDATE_CONFIGURATION_REQUEST)).exchange();
        final var savedConfiguration = mongo.findById(Data.ID, Configuration.class);
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(savedConfiguration).usingRecursiveComparison().isEqualTo(Data.UPDATE_CONFIGURATION_REQUEST);
        assertConfigurationsWerePublished();
    }

    @Test
    void shouldReturnNoContentWhenUpdatingValue() {
        mongo.save(Data.CONFIGURATION);
        final var result = mvc.patch().uri("/configurations/{id}/value/{value}", Data.ID, Data.UPDATED_VALUE).contentType(MediaType.APPLICATION_JSON).exchange();
        final var savedConfiguration = mongo.findById(Data.ID, Configuration.class);
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(savedConfiguration).isNotNull();
        Assertions.assertThat(savedConfiguration.getValue()).isEqualTo(Data.UPDATED_VALUE);
        assertConfigurationsWerePublished();
    }

    @ParameterizedTest
    @ValueSource(strings = {Data.NON_EXISTENT_ID, Data.ID})
    void shouldReturnNoContentWhenDeletingConfiguration(final String id) {
        mongo.save(Data.CONFIGURATION);
        assertConfigurationsWerePublished();
        final var result = mvc.delete().uri("/configurations/{id}", id).exchange();
        Assertions.assertThat(result).hasStatus(HttpStatus.NO_CONTENT);
        Assertions.assertThat(mongo.findById(id, Configuration.class)).isNull();
        assertConfigurationsWerePublished();
    }

    @Test
    void shouldRepublishConfigurationsWhenRedisReconnectsWithoutData() throws Exception {
        mongo.save(Data.CONFIGURATION);
        assertConfigurationsWerePublished();
        redis.delete(ConfigurationEvent.STREAM);
        redisContainer.execInContainer("redis-cli", "CLIENT", "KILL", "TYPE", "normal");
        Awaitility.waitAtMost(Duration.ofSeconds(10)).until(() -> redis.hasKey(ConfigurationEvent.STREAM));
    }

    private void assertConfigurationsWerePublished() {
        final var expected = new HashSet<>(mongo.findAll(com.company.starter.configuration.Configuration.class, "configurations"));
        Awaitility.waitAtMost(Duration.ofSeconds(10)).until(() -> new HashSet<>(configurationService.get()).equals(expected));
    }
}
