package com.company.notificationservice.shared;

import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

@TestConfiguration
@Import({
    KafkaTestConfiguration.class,
    MailTestConfiguration.class,
    MongoTestConfiguration.class,
    RedisTestConfiguration.class
})
public class SpringBootTestConfiguration {
    @Bean
    public ClientRegistrationRepository clientRegistrationRepositoryMock() {
        return Mockito.mock(ClientRegistrationRepository.class);
    }
}
