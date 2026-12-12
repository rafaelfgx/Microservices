package com.company.configurationservice.configuration.listeners;

import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationEvent;
import com.company.starter.configuration.Configuration;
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
public class ConfigurationEventListener {
    private final ConfigurationRepository configurationRepository;
    private final StringRedisTemplate redisTemplate;

    @KafkaListener(topics = "configurations")
    public void listen(@Payload @Valid final ConfigurationEvent event) {
        final var configurations = configurationRepository.findAllBy(Configuration.class);
        final var record = StreamRecords.objectBacked(new com.company.starter.configuration.ConfigurationEvent(configurations)).withStreamKey("configurations");
        redisTemplate.opsForStream().add(record, XAddOptions.maxlen(1));
        log.at().info().marker("Configuration").message("Published").log();
    }
}
