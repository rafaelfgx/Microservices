package com.company.starter.configuration;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.convert.ApplicationConversionService;
import org.springframework.data.redis.connection.stream.ObjectRecord;

import java.util.List;

class ConfigurationListenerTest {
    private final ConfigurationService configurationService = new ConfigurationService(new ApplicationConversionService());
    private final ConfigurationListener configurationListener = new ConfigurationListener(configurationService);

    private void listen(final List<Configuration> configurations) {
        configurationListener.onMessage(ObjectRecord.create("configurations", new ConfigurationEvent(configurations)));
    }

    @Test
    void shouldSetConfigurationsWhenMessageIsListened() {
        listen(List.of(new Configuration("id", "value", "description", "group")));
        Assertions.assertThat(configurationService.getValue("id", String.class)).contains("value");
    }

    @Test
    void shouldReplaceConfigurationsWhenNewMessageIsListened() {
        listen(List.of(new Configuration("id", "old", "description", "group")));
        listen(List.of(new Configuration("id", "new", "description", "group")));
        Assertions.assertThat(configurationService.getValue("id", String.class)).contains("new");
    }
}
