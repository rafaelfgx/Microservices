package com.company.configurationservice.configuration.listeners;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.starter.configuration.Configuration;
import com.company.starter.configuration.ConfigurationEvent;
import jakarta.validation.Valid;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@CustomLog
@RequiredArgsConstructor
@Component
public class ConfigurationChangedEventListener {
    private final ConfigurationRepository configurationRepository;
    private final StringRedisTemplate redisTemplate;

    @KafkaListener(topics = "configurations.changed")
    public void listen(@Payload @Valid final ConfigurationChangedEvent event) {
        final var configurations = configurationRepository.findAllBy(Configuration.class);
        final var record = StreamRecords.objectBacked(new ConfigurationEvent(configurations)).withStreamKey("configurations");
        redisTemplate.opsForStream().add(record, XAddOptions.maxlen(1));
        log.at().info().marker("Configuration").message("Published").log();
    }
}
