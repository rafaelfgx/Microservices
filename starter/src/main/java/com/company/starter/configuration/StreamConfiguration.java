package com.company.starter.configuration;

import lombok.CustomLog;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.ObjectRecord;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamReadRequest;
import org.springframework.util.ErrorHandler;

@CustomLog
@Configuration(proxyBeanMethods = false)
public class StreamConfiguration {
    @Bean
    public StreamMessageListenerContainer<String, ObjectRecord<String, ConfigurationEvent>> configurationStreamContainer(final RedisConnectionFactory factory, final ConfigurationListener listener) {
        final var container = StreamMessageListenerContainer.create(factory, StreamMessageListenerContainerOptions.builder().targetType(ConfigurationEvent.class).build());
        final ErrorHandler handler = throwable -> log.at().error().marker("Configuration").message("Error").exception(throwable).enabled(container.isRunning()).log();
        final var request = StreamReadRequest.builder(StreamOffset.fromStart(ConfigurationEvent.STREAM)).cancelOnError(_ -> false).errorHandler(handler).build();
        container.register(request, listener);
        return container;
    }
}
