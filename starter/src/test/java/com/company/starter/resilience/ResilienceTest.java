package com.company.starter.resilience;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@EnableResilientMethods
@SpringBootTest(classes = { ResilienceService.class, RetryLogger.class })
@TestPropertySource(properties = "spring.config.import=classpath:starter.yml")
class ResilienceTest {
    @MockitoSpyBean
    ResilienceService resilienceService;

    @Test
    void shouldRetryThreeTimesWhenRetryableExceptionIsThrown() throws Exception {
        Assertions.assertThatThrownBy(() -> resilienceService.retryable()).isInstanceOf(Exception.class);
        Mockito.verify(resilienceService, Mockito.times(3)).retryable();
    }

    @Test
    void shouldNotRetryWhenNonRetryableExceptionIsThrown() {
        Assertions.assertThatThrownBy(() -> resilienceService.nonRetryable()).isInstanceOf(Exception.class);
        Mockito.verify(resilienceService, Mockito.times(1)).nonRetryable();
    }
}
