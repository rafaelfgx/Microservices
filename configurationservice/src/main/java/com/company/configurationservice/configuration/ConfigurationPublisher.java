package com.company.configurationservice.configuration;

import com.company.starter.configuration.Configuration;
import com.company.starter.configuration.ConfigurationEvent;
import com.company.starter.resilience.DefaultRetryable;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.connection.RedisStreamCommands.XAddOptions;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@CustomLog
@RequiredArgsConstructor
@Component
public class ConfigurationPublisher {
    private final StringRedisTemplate redisTemplate;

    @DefaultRetryable
    public void publish(final List<Configuration> configurations) {
        final var record = StreamRecords.objectBacked(new ConfigurationEvent(configurations)).withStreamKey(ConfigurationEvent.STREAM);
        redisTemplate.opsForStream().add(record, XAddOptions.maxlen(1));
        log.at().info().marker("Configuration").message("Published").log();
    }
}
