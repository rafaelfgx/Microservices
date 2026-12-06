package com.company.configurationservice.configuration.listeners;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.configurationservice.shared.Data;
import com.company.starter.configuration.Configuration;
import com.company.starter.configuration.ConfigurationEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.Record;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

class ConfigurationChangedEventListenerTest {
    private final ConfigurationRepository configurationRepository = Mockito.mock();
    private final StringRedisTemplate redisTemplate = Mockito.mock();
    private final StreamOperations<String, Object, Object> streamOperations = Mockito.mock();
    private final ConfigurationChangedEventListener listener = new ConfigurationChangedEventListener(configurationRepository, redisTemplate);

    @Test
    void shouldPublishLatestConfigurationsWhenChangeEventIsReceived() {
        final var configurations = List.of(Data.CONFIGURATION_RESPONSE);
        Mockito.when(configurationRepository.findAllBy(Configuration.class)).thenReturn(configurations);
        Mockito.when(redisTemplate.opsForStream()).thenReturn(streamOperations);
        listener.listen(new ConfigurationChangedEvent());
        Mockito.verify(configurationRepository).findAllBy(Configuration.class);
        final ArgumentCaptor<Record<String, Object>> recordCaptor = ArgumentCaptor.captor();
        final ArgumentCaptor<XAddOptions> optionsCaptor = ArgumentCaptor.captor();
        Mockito.verify(streamOperations).add(recordCaptor.capture(), optionsCaptor.capture());
        Assertions.assertEquals("configurations", recordCaptor.getValue().getStream());
        Assertions.assertEquals(new ConfigurationEvent(configurations), recordCaptor.getValue().getValue());
        Assertions.assertEquals(Long.valueOf(1), optionsCaptor.getValue().getMaxlen());
        Mockito.verify(redisTemplate).opsForStream();
        Mockito.verifyNoMoreInteractions(configurationRepository, redisTemplate, streamOperations);
    }

    @Test
    void shouldPublishEmptyConfigurationsWhenNoneExist() {
        Mockito.when(configurationRepository.findAllBy(Configuration.class)).thenReturn(List.of());
        Mockito.when(redisTemplate.opsForStream()).thenReturn(streamOperations);
        listener.listen(new ConfigurationChangedEvent());
        final ArgumentCaptor<Record<String, Object>> recordCaptor = ArgumentCaptor.captor();
        Mockito.verify(streamOperations).add(recordCaptor.capture(), Mockito.any(XAddOptions.class));
        Assertions.assertEquals(new ConfigurationEvent(List.of()), recordCaptor.getValue().getValue());
    }
}
