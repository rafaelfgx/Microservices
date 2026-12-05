package com.company.configurationservice.configuration.handlers;

import com.company.configurationservice.configuration.Configuration;
import com.company.configurationservice.configuration.ConfigurationMapper;
import com.company.configurationservice.configuration.ConfigurationRepository;
import com.company.configurationservice.configuration.events.ConfigurationChangedEvent;
import com.company.configurationservice.configuration.requests.DeleteConfigurationRequest;
import com.company.configurationservice.configuration.requests.UpdateConfigurationValueRequest;
import com.company.configurationservice.shared.Data;
import com.company.starter.outbox.OutboxService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;

import java.util.Optional;

class ConfigurationChangeHandlersTest {
    private final ConfigurationMapper configurationMapper = Mockito.mock();
    private final ConfigurationRepository configurationRepository = Mockito.mock();
    private final OutboxService outboxService = Mockito.mock();

    @Test
    void shouldQueueEventAfterCreatingConfiguration() {
        final var configuration = new Configuration(Data.ID, Data.VALUE, Data.DESCRIPTION, Data.GROUP);
        Mockito.when(configurationMapper.toConfiguration(Data.CREATE_CONFIGURATION_REQUEST)).thenReturn(configuration);
        final var handler = new CreateConfigurationHandler(configurationMapper, configurationRepository, outboxService);
        Assertions.assertEquals(HttpStatus.CREATED, handler.handle(Data.CREATE_CONFIGURATION_REQUEST).getStatusCode());
        final var order = Mockito.inOrder(configurationRepository, outboxService);
        order.verify(configurationRepository).save(configuration);
        order.verify(outboxService).save("configurations.changed", "configurations", new ConfigurationChangedEvent());
    }

    @Test
    void shouldQueueEventAfterUpdatingConfiguration() {
        final var configuration = new Configuration(Data.ID, Data.UPDATED_VALUE, Data.UPDATED_DESCRIPTION, Data.UPDATED_GROUP);
        Mockito.when(configurationMapper.toConfiguration(Data.UPDATE_CONFIGURATION_REQUEST)).thenReturn(configuration);
        final var handler = new UpdateConfigurationHandler(configurationMapper, configurationRepository, outboxService);
        Assertions.assertEquals(HttpStatus.NO_CONTENT, handler.handle(Data.UPDATE_CONFIGURATION_REQUEST).getStatusCode());
        final var order = Mockito.inOrder(configurationRepository, outboxService);
        order.verify(configurationRepository).save(configuration);
        order.verify(outboxService).save("configurations.changed", "configurations", new ConfigurationChangedEvent());
    }

    @Test
    void shouldQueueEventAfterDeletingConfiguration() {
        final var handler = new DeleteConfigurationHandler(configurationRepository, outboxService);
        Assertions.assertEquals(HttpStatus.NO_CONTENT, handler.handle(new DeleteConfigurationRequest(Data.ID)).getStatusCode());
        final var order = Mockito.inOrder(configurationRepository, outboxService);
        order.verify(configurationRepository).deleteById(Data.ID);
        order.verify(outboxService).save("configurations.changed", "configurations", new ConfigurationChangedEvent());
    }

    @Test
    void shouldQueueEventAfterUpdatingConfigurationValue() {
        final var configuration = new Configuration(Data.ID, Data.VALUE, Data.DESCRIPTION, Data.GROUP);
        Mockito.when(configurationRepository.findById(Data.ID)).thenReturn(Optional.of(configuration));
        final var handler = new UpdateConfigurationValueHandler(configurationRepository, outboxService);
        Assertions.assertEquals(HttpStatus.NO_CONTENT, handler.handle(new UpdateConfigurationValueRequest(Data.ID, Data.UPDATED_VALUE)).getStatusCode());
        Assertions.assertEquals(Data.UPDATED_VALUE, configuration.getValue());
        final var order = Mockito.inOrder(configurationRepository, outboxService);
        order.verify(configurationRepository).findById(Data.ID);
        order.verify(configurationRepository).save(configuration);
        order.verify(outboxService).save("configurations.changed", "configurations", new ConfigurationChangedEvent());
    }

    @Test
    void shouldNotQueueEventWhenConfigurationValueCannotBeUpdated() {
        Mockito.when(configurationRepository.findById(Data.ID)).thenReturn(Optional.empty());
        final var handler = new UpdateConfigurationValueHandler(configurationRepository, outboxService);
        Assertions.assertEquals(HttpStatus.NO_CONTENT, handler.handle(new UpdateConfigurationValueRequest(Data.ID, Data.UPDATED_VALUE)).getStatusCode());
        Mockito.verify(configurationRepository).findById(Data.ID);
        Mockito.verifyNoMoreInteractions(configurationRepository);
        Mockito.verifyNoInteractions(outboxService);
    }
}
