package com.company.starter.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import lombok.CustomLog;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

@CustomLog
class LoggingTest {
    @Test
    void shouldCreateLoggerWhenTypeIsProvided() {
        Assertions.assertThat(log).isInstanceOf(Slf4jApplicationLogger.class);
        Assertions.assertThat(ApplicationLoggerFactory.getLogger(LoggingTest.class)).isInstanceOf(Slf4jApplicationLogger.class);
    }

    @Test
    void shouldRejectLoggerWhenTypeIsNull() {
        Assertions.assertThatThrownBy(() -> new Slf4jApplicationLogger(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void shouldRejectEventWhenMarkerIsNull() {
        createAppender();
        Assertions.assertThatThrownBy(() -> log.at().info().marker(null).message("Message").log()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldLogEventWhenMessageIsNull() {
        final var appender = createAppender();
        log.at().info().marker("Marker").message(null).log();
        Assertions.assertThat(appender.list).singleElement().extracting(ILoggingEvent::getMessage).isNull();
    }

    @Test
    void shouldLogEventWhenAttributeKeyIsNull() {
        final var appender = createAppender();
        log.at().info().marker("Marker").message("Message").attribute(null, "value").log();
        Assertions.assertThat(appender.list).singleElement().extracting(event -> event.getKeyValuePairs().getFirst()).satisfies(pair -> {
            Assertions.assertThat(pair.key).isNull();
            Assertions.assertThat(pair.value).isEqualTo("value");
        });
    }

    @Test
    void shouldLogEventsWithMarkerAndAttributesWhenLevelIsEnabled() {
        final var appender = createAppender();
        log.at().info().marker("Marker").message("Message").attribute("first", 1).attribute("second", null).log();
        log.at().warn().marker("Marker").message("Message").attribute("first", 1).attribute("second", null).log();
        log.at().error().marker("Marker").message("Message").attribute("first", 1).attribute("second", null).log();
        Assertions.assertThat(appender.list).extracting(ILoggingEvent::getLevel).containsExactly(Level.INFO, Level.WARN, Level.ERROR);

        for (final var event : appender.list) {
            Assertions.assertThat(event.getFormattedMessage()).isEqualTo("Message");
            Assertions.assertThat(event.getMarkerList().getFirst().getName()).isEqualTo("Marker");
            Assertions.assertThat(event.getKeyValuePairs()).hasSize(2);
            Assertions.assertThat(event.getKeyValuePairs().getFirst().key).isEqualTo("first");
            Assertions.assertThat(event.getKeyValuePairs().getFirst().value).isEqualTo(1);
            Assertions.assertThat(event.getKeyValuePairs().getLast().key).isEqualTo("second");
            Assertions.assertThat(event.getKeyValuePairs().getLast().value).isNull();
            Assertions.assertThat(event.getThrowableProxy()).isNull();
        }
    }

    @Test
    void shouldLogEventsWhenOptionalStepsAreOrderedDifferently() {
        final var appender = createAppender();
        final var exception = new IllegalStateException("failure");
        log.at().info().marker("Marker").message("Message").attribute("first", 1).attribute("second", 2).enabled(true).log();
        log.at().warn().marker("Marker").message("Message").exception(exception).attribute("first", 1).enabled(true).log();
        log.at().error().marker("Marker").message("Message").exception(exception).attribute("first", 1).attribute("second", 2).enabled(true).log();
        Assertions.assertThat(appender.list).hasSize(3);
        Assertions.assertThat(appender.list.get(0).getKeyValuePairs()).hasSize(2);
        Assertions.assertThat(appender.list.get(1).getThrowableProxy()).isNotNull();
        Assertions.assertThat(appender.list.get(2).getKeyValuePairs()).hasSize(2);
        Assertions.assertThat(appender.list.get(2).getThrowableProxy().getMessage()).isEqualTo(exception.getMessage());
    }

    @Test
    void shouldLogEventWithMarkerWhenMarkerIsEmpty() {
        final var appender = createAppender();
        log.at().info().marker("").message("Message").log();
        Assertions.assertThat(appender.list).singleElement().extracting(event -> event.getMarkerList().getFirst().getName()).isEqualTo("");
    }

    @Test
    void shouldSkipEventsWhenDisabled() {
        final var appender = createAppender();
        log.at().info().marker("Marker").message("Message").attribute("key", "value").enabled(false).log();
        log.at().warn().marker("Marker").message("Message").enabled(false).log();
        log.at().error().marker("Marker").message("Message").enabled(false).log();
        Assertions.assertThat(appender.list).isEmpty();
    }

    @Test
    void shouldSkipEventsWhenLevelIsOff() {
        final var appender = createAppender();
        ((Logger) LoggerFactory.getLogger(LoggingTest.class)).setLevel(Level.OFF);
        log.at().info().marker("Marker").message("Message").log();
        log.at().warn().marker("Marker").message("Message").log();
        log.at().error().marker("Marker").message("Message").log();
        Assertions.assertThat(appender.list).isEmpty();
    }

    private ListAppender<ILoggingEvent> createAppender() {
        final var logger = (Logger) LoggerFactory.getLogger(LoggingTest.class);
        logger.setLevel(Level.INFO);
        final var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }
}
