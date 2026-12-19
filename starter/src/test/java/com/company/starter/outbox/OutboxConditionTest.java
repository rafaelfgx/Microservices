package com.company.starter.outbox;

import com.company.starter.MongoTestConfiguration;
import com.company.starter.notification.NotificationService;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;

@DataMongoTest
@Import({
    MongoTestConfiguration.class,
    NotificationService.class,
    OutboxController.class,
    OutboxInitializer.class,
    OutboxProperties.class,
    OutboxScheduler.class,
    OutboxSchedulerRepository.class,
    OutboxService.class
})
class OutboxConditionTest {
    @Autowired
    ApplicationContext context;

    @Test
    void shouldNotRegisterOutboxWhenDisabled() {
        Assertions.assertThat(context.getBeanNamesForType(NotificationService.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxController.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxInitializer.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxProperties.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxRepository.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxScheduler.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxSchedulerRepository.class)).isEmpty();
        Assertions.assertThat(context.getBeanNamesForType(OutboxService.class)).isEmpty();
    }
}
