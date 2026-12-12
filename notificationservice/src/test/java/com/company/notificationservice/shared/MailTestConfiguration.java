package com.company.notificationservice.shared;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;

@TestConfiguration
public class MailTestConfiguration {
    public static final int API_PORT = 8025;
    private static final int SMTP_PORT = 1025;

    @Bean
    public GenericContainer<?> mailContainer() {
        return new GenericContainer<>("axllent/mailpit")
            .withEnv("MP_SMTP_AUTH", "admin:password")
            .withEnv("MP_SMTP_AUTH_ALLOW_INSECURE", "true")
            .withExposedPorts(SMTP_PORT, API_PORT);
    }

    @Bean
    public DynamicPropertyRegistrar mailProperties(final GenericContainer<?> mailContainer) {
        return registry -> {
            registry.add("spring.mail.host", mailContainer::getHost);
            registry.add("spring.mail.port", () -> mailContainer.getMappedPort(SMTP_PORT));
        };
    }
}
