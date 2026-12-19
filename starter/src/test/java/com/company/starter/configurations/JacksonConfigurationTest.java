package com.company.starter.configurations;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.cfg.DateTimeFeature;

import java.util.HashMap;
import java.util.Map;

@JsonTest
@TestPropertySource(properties = "spring.config.import=classpath:starter.yml")
class JacksonConfigurationTest {
    @Autowired
    ObjectMapper objectMapper;

    @Test
    void shouldEnableExpectedFeaturesWhenObjectMapperIsConfigured() {
        Assertions.assertThat(objectMapper.isEnabled(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)).isFalse();
        Assertions.assertThat(objectMapper.isEnabled(DateTimeFeature.WRITE_DURATIONS_AS_TIMESTAMPS)).isFalse();

        Assertions.assertThat(objectMapper.isEnabled(SerializationFeature.FAIL_ON_EMPTY_BEANS)).isFalse();
        Assertions.assertThat(objectMapper.isEnabled(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)).isTrue();

        Assertions.assertThat(objectMapper.isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)).isFalse();
        Assertions.assertThat(objectMapper.isEnabled(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)).isFalse();
        Assertions.assertThat(objectMapper.isEnabled(DeserializationFeature.ACCEPT_EMPTY_ARRAY_AS_NULL_OBJECT)).isTrue();
        Assertions.assertThat(objectMapper.isEnabled(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT)).isTrue();
        Assertions.assertThat(objectMapper.isEnabled(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)).isTrue();

        final var defaultInclusion = objectMapper.serializationConfig().getDefaultPropertyInclusion();
        Assertions.assertThat(defaultInclusion.getValueInclusion()).isEqualTo(JsonInclude.Include.NON_EMPTY);
        Assertions.assertThat(defaultInclusion.getContentInclusion()).isEqualTo(JsonInclude.Include.NON_EMPTY);
    }

    @Test
    void shouldOmitPropertyWhenValueIsEmpty() {
        final var map = new HashMap<String, String>();
        map.put("key", "value");
        map.put("empty", "");
        final var node = objectMapper.readTree(objectMapper.writeValueAsString(map));
        Assertions.assertThat(node.get("key").asString()).isEqualTo("value");
        Assertions.assertThat(node.has("empty")).isFalse();
    }

    @Test
    void shouldReturnNullWhenDeserializingEmptyString() {
        final var json = objectMapper.writeValueAsString("");
        Assertions.assertThat(objectMapper.readValue(json, Map.class)).isNull();
    }
}
