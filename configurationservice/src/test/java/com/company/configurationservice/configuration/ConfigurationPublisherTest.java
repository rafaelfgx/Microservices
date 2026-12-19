package com.company.configurationservice.configuration;

import com.company.starter.configuration.Configuration;
import com.company.starter.configuration.ConfigurationEvent;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.Record;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

class ConfigurationPublisherTest {
    private final StringRedisTemplate redisTemplate = Mockito.mock();
    private final StreamOperations<String, Object, Object> streamOperations = Mockito.mock();
    private final ConfigurationPublisher publisher = new ConfigurationPublisher(redisTemplate);

    @Test
    void shouldAddOnlyLatestConfigurationsToStreamWhenPublishing() {
        final var configurations = List.of(new Configuration("id", "value", "description", "group"));
        Mockito.when(redisTemplate.opsForStream()).thenReturn(streamOperations);
        publisher.publish(configurations);
        final ArgumentCaptor<Record<String, Object>> recordCaptor = ArgumentCaptor.captor();
        final ArgumentCaptor<XAddOptions> optionsCaptor = ArgumentCaptor.captor();
        Mockito.verify(streamOperations).add(recordCaptor.capture(), optionsCaptor.capture());
        Assertions.assertThat(recordCaptor.getValue().getStream()).isEqualTo(ConfigurationEvent.STREAM);
        Assertions.assertThat(recordCaptor.getValue().getValue()).isEqualTo(new ConfigurationEvent(configurations));
        Assertions.assertThat(optionsCaptor.getValue().getMaxlen()).isEqualTo(Long.valueOf(1));
    }
}
