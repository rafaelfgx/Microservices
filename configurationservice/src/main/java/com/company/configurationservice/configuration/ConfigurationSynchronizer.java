package com.company.configurationservice.configuration;

import com.company.starter.configuration.Configuration;
import io.lettuce.core.Subscription;
import io.lettuce.core.event.connection.ConnectionActivatedEvent;
import io.lettuce.core.event.connection.ReconnectAttemptEvent;
import io.lettuce.core.resource.ClientResources;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.messaging.ChangeStreamRequest;
import org.springframework.data.mongodb.core.messaging.DefaultMessageListenerContainer;
import org.springframework.data.mongodb.core.messaging.MessageListenerContainer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

@CustomLog
@RequiredArgsConstructor
@Component
public class ConfigurationSynchronizer {
    private final ConfigurationRepository configurationRepository;
    private final ConfigurationPublisher configurationPublisher;
    private final ObjectProvider<MessageListenerContainer> container;

    @Bean
    public MessageListenerContainer configurationChangeContainer(final MongoTemplate mongoTemplate) {
        return new DefaultMessageListenerContainer(mongoTemplate);
    }

    @Bean
    public Subscription configurationReconnectSubscription(final ClientResources clientResources) {
        final var reconnecting = new AtomicBoolean();

        return clientResources.eventBus().subscribe(event -> {
            final var reconnected = switch (event) {
                case ReconnectAttemptEvent _ -> { reconnecting.set(true); yield false; }
                case ConnectionActivatedEvent _ -> reconnecting.getAndSet(false);
                default -> false;
            };

            if (reconnected) Thread.startVirtualThread(this::publishSafely);
        });
    }

    @EventListener(ApplicationReadyEvent.class)
    public void listen() throws InterruptedException {
        subscribe();
        publish();
    }

    private void subscribe() throws InterruptedException {
        final var request = ChangeStreamRequest.builder(_ -> publishSafely()).collection("configurations").build();
        container.getObject().register(request, Object.class, this::resubscribe).await(Duration.ofSeconds(10));
    }

    private void resubscribe(final Throwable error) {
        log.at().error().marker("Configuration").message("Resubscribing").exception(error).log();

        try {
            subscribe();
            publishSafely();
        } catch (final InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void publishSafely() {
        try {
            publish();
        } catch (final RuntimeException exception) {
            log.at().error().marker("Configuration").message("Error").exception(exception).log();
        }
    }

    private synchronized void publish() {
        configurationPublisher.publish(configurationRepository.findAllBy(Configuration.class));
    }
}
