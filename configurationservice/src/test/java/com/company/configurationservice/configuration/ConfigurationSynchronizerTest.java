package com.company.configurationservice.configuration;

import com.company.configurationservice.shared.Data;
import com.company.starter.configuration.Configuration;
import com.mongodb.client.model.changestream.ChangeStreamDocument;
import io.lettuce.core.event.Event;
import io.lettuce.core.event.EventBus;
import io.lettuce.core.event.connection.ConnectionActivatedEvent;
import io.lettuce.core.event.connection.DisconnectedEvent;
import io.lettuce.core.event.connection.ReconnectAttemptEvent;
import io.lettuce.core.resource.ClientResources;
import org.bson.Document;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.mongodb.core.messaging.ChangeStreamRequest;
import org.springframework.data.mongodb.core.messaging.Message;
import org.springframework.data.mongodb.core.messaging.MessageListenerContainer;
import org.springframework.data.mongodb.core.messaging.Subscription;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.util.ErrorHandler;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

class ConfigurationSynchronizerTest {
    private static final List<Configuration> CONFIGURATIONS = List.of(Data.CONFIGURATION_RESPONSE);
    private static final InetSocketAddress ADDRESS = new InetSocketAddress(0);
    private static final Event RECONNECT_ATTEMPT = new ReconnectAttemptEvent(ADDRESS, ADDRESS, 1);
    private static final Event CONNECTION_ACTIVATED = new ConnectionActivatedEvent(ADDRESS, ADDRESS);
    private static final Event DISCONNECTED = new DisconnectedEvent(ADDRESS, ADDRESS);

    private final ConfigurationRepository repository = Mockito.mock();
    private final ConfigurationPublisher publisher = Mockito.mock();
    private final MessageListenerContainer container = Mockito.mock();
    private final ObjectProvider<MessageListenerContainer> containerProvider = Mockito.mock();
    private final Subscription subscription = Mockito.mock();
    private final ClientResources clientResources = Mockito.mock();
    private final EventBus eventBus = Mockito.mock();
    private final ConfigurationSynchronizer synchronizer = new ConfigurationSynchronizer(repository, publisher, containerProvider);

    @BeforeEach
    void beforeEach() {
        Mockito.when(repository.findAllBy(Configuration.class)).thenReturn(CONFIGURATIONS);
        Mockito.when(containerProvider.getObject()).thenReturn(container);
        Mockito.when(container.register(Mockito.any(), Mockito.eq(Object.class), Mockito.any())).thenReturn(subscription);
    }

    @Test
    void shouldPublishConfigurationsAfterSubscriptionIsActiveWhenListeningStarts() throws InterruptedException {
        synchronizer.listen();
        final var order = Mockito.inOrder(subscription, publisher);
        order.verify(subscription).await(Duration.ofSeconds(10));
        order.verify(publisher).publish(CONFIGURATIONS);
    }

    @Test
    void shouldFailStartupWhenInitialPublishFails() {
        Mockito.doThrow(new RedisConnectionFailureException("down")).when(publisher).publish(CONFIGURATIONS);
        Assertions.assertThatThrownBy(synchronizer::listen).isInstanceOf(RedisConnectionFailureException.class);
    }

    @Test
    void shouldPublishConfigurationsWhenRedisReconnects() {
        emit(DISCONNECTED, RECONNECT_ATTEMPT, CONNECTION_ACTIVATED);
        Mockito.verify(publisher, Mockito.timeout(1000)).publish(CONFIGURATIONS);
    }

    @Test
    void shouldNotPublishConfigurationsWhenNewConnectionIsActivatedWithoutReconnect() {
        emit(CONNECTION_ACTIVATED, RECONNECT_ATTEMPT, CONNECTION_ACTIVATED, CONNECTION_ACTIVATED);
        Mockito.verify(publisher, Mockito.timeout(1000)).publish(CONFIGURATIONS);
        Mockito.verify(publisher, Mockito.after(100)).publish(CONFIGURATIONS);
    }

    @Test
    void shouldKeepPublishingOnReconnectWhenPreviousPublishFailed() {
        Mockito.doThrow(new RedisConnectionFailureException("down")).doNothing().when(publisher).publish(CONFIGURATIONS);
        emit(RECONNECT_ATTEMPT, CONNECTION_ACTIVATED, RECONNECT_ATTEMPT, CONNECTION_ACTIVATED);
        Mockito.verify(publisher, Mockito.timeout(1000).times(2)).publish(CONFIGURATIONS);
    }

    @Test
    void shouldNotStopListeningWhenPublishingChangeFails() throws InterruptedException {
        synchronizer.listen();
        Mockito.doThrow(new RedisConnectionFailureException("down")).when(publisher).publish(CONFIGURATIONS);
        final ArgumentCaptor<ChangeStreamRequest<Object>> request = ArgumentCaptor.captor();
        Mockito.verify(container).register(request.capture(), Mockito.eq(Object.class), Mockito.any());
        Assertions.assertThatCode(() -> request.getValue().getMessageListener().onMessage(Mockito.<Message<ChangeStreamDocument<Document>, Object>>mock())).doesNotThrowAnyException();
        Mockito.verify(publisher, Mockito.times(2)).publish(CONFIGURATIONS);
    }

    @Test
    void shouldResubscribeAndPublishConfigurationsWhenSubscriptionFails() throws InterruptedException {
        synchronizer.listen();
        errorHandler().handleError(new DataAccessResourceFailureException("down"));
        Mockito.verify(container, Mockito.times(2)).register(Mockito.any(), Mockito.eq(Object.class), Mockito.any());
        final var order = Mockito.inOrder(subscription, publisher);
        order.verify(subscription).await(Duration.ofSeconds(10));
        order.verify(publisher).publish(CONFIGURATIONS);
        order.verify(subscription).await(Duration.ofSeconds(10));
        order.verify(publisher).publish(CONFIGURATIONS);
    }

    @Test
    void shouldStopResubscribingWhenInterrupted() throws InterruptedException {
        synchronizer.listen();
        Mockito.when(subscription.await(Duration.ofSeconds(10))).thenThrow(new InterruptedException());
        errorHandler().handleError(new DataAccessResourceFailureException("down"));
        Assertions.assertThat(Thread.interrupted()).isTrue();
        Mockito.verify(publisher).publish(CONFIGURATIONS);
    }

    private ErrorHandler errorHandler() {
        final ArgumentCaptor<ErrorHandler> errorHandler = ArgumentCaptor.captor();
        Mockito.verify(container).register(Mockito.any(), Mockito.eq(Object.class), errorHandler.capture());
        return errorHandler.getValue();
    }

    private void emit(final Event... events) {
        Mockito.when(clientResources.eventBus()).thenReturn(eventBus);
        synchronizer.configurationReconnectSubscription(clientResources);
        final ArgumentCaptor<Consumer<Event>> consumer = ArgumentCaptor.captor();
        Mockito.verify(eventBus).subscribe(consumer.capture());
        for (final var event : events) consumer.getValue().accept(event);
    }
}
