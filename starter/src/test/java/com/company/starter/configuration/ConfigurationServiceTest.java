package com.company.starter.configuration;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.springframework.boot.convert.ApplicationConversionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;

class ConfigurationServiceTest {
    private final ConfigurationService configurationService = new ConfigurationService(new ApplicationConversionService());

    @Test
    void shouldReturnAllConfigurationsWhenGetIsCalled() {
        final var configuration = new Configuration("id", "value", "description", "group");
        configure(configuration);
        Assertions.assertThat(configurationService.get()).containsExactly(configuration);
    }

    @Test
    void shouldReturnEmptyOptionalWhenIdDoesNotExist() {
        Assertions.assertThat(configurationService.get("id")).isEmpty();
    }

    @Test
    void shouldBeCaseInsensitiveWhenSearchingById() {
        configure(new Configuration("id", "value", "description", "group"));
        Assertions.assertThat(Stream.of("id", "Id", "iD", "ID").map(configurationService::get)).allSatisfy(configuration -> Assertions.assertThat(configuration).isPresent());
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldHandleGracefullyWhenConfigurationsAreNullOrEmpty(final List<Configuration> configurations) {
        configurationService.setConfigurations(configurations);
        Assertions.assertThat(configurationService.get("id")).isEmpty();
        Assertions.assertThat(configurationService.getString("id")).isEmpty();
    }

    @Test
    void shouldReflectNewValuesWhenConfigurationsAreUpdated() {
        configure(new Configuration("timeout", 1000, "Old", "System"));
        Assertions.assertThat(configurationService.getInteger("timeout")).contains(1000);
        configure(new Configuration("timeout", 5000, "New", "System"));
        Assertions.assertThat(configurationService.getInteger("timeout")).contains(5000);
    }

    @Test
    void shouldReturnLastMatchWhenDuplicateIdsExistInList() {
        configure(new Configuration("duplicate", "first", "description", "group"), new Configuration("duplicate", "second", "description", "group"));
        Assertions.assertThat(configurationService.getString("duplicate")).contains("second");
    }

    @ParameterizedTest
    @MethodSource("conversions")
    void shouldConvertValueWhenTargetTypeIsSupported(final Object value, final BiFunction<ConfigurationService, String, Optional<?>> getter, final Object expected) {
        configure(new Configuration("id", value, "description", "group"));
        Assertions.assertThat(getter.apply(configurationService, "id")).isEqualTo(Optional.ofNullable(expected));
        Assertions.assertThat(getter.apply(configurationService, "inexistent")).isEmpty();
    }

    private static Stream<Arguments> conversions() {
        return Stream.of(
            conversion("value", ConfigurationService::getString, "value"),
            conversion(123, ConfigurationService::getString, "123"),
            conversion(true, ConfigurationService::getString, "true"),
            conversion("", ConfigurationService::getString, ""),
            conversion(null, ConfigurationService::getString, null),
            conversion(false, ConfigurationService::getBoolean, false),
            conversion(true, ConfigurationService::getBoolean, true),
            conversion("false", ConfigurationService::getBoolean, false),
            conversion("true", ConfigurationService::getBoolean, true),
            conversion(0, ConfigurationService::getBoolean, false),
            conversion(1, ConfigurationService::getBoolean, true),
            conversion("test", ConfigurationService::getBoolean, null),
            conversion(null, ConfigurationService::getBoolean, null),
            conversion(50, ConfigurationService::getInteger, 50),
            conversion("100", ConfigurationService::getInteger, 100),
            conversion("not-a-number", ConfigurationService::getInteger, null),
            conversion(null, ConfigurationService::getInteger, null),
            conversion(500L, ConfigurationService::getLong, 500L),
            conversion("1000", ConfigurationService::getLong, 1000L),
            conversion("abc", ConfigurationService::getLong, null),
            conversion(null, ConfigurationService::getLong, null),
            conversion(new BigDecimal("12.34"), ConfigurationService::getDecimal, new BigDecimal("12.34")),
            conversion("56.78", ConfigurationService::getDecimal, new BigDecimal("56.78")),
            conversion("abc", ConfigurationService::getDecimal, null),
            conversion(null, ConfigurationService::getDecimal, null),
            conversion("2026-12-31", ConfigurationService::getDate, LocalDate.of(2026, 12, 31)),
            conversion("invalid-date", ConfigurationService::getDate, null),
            conversion(null, ConfigurationService::getDate, null),
            conversion("2026-12-31T10:15:30", ConfigurationService::getDateTime, LocalDateTime.of(2026, 12, 31, 10, 15, 30)),
            conversion("invalid-datetime", ConfigurationService::getDateTime, null),
            conversion(null, ConfigurationService::getDateTime, null)
        );
    }

    private static Arguments conversion(final Object value, final BiFunction<ConfigurationService, String, Optional<?>> getter, final Object expected) {
        return Arguments.of(value, getter, expected);
    }

    private void configure(final Configuration... configurations) {
        configurationService.setConfigurations(List.of(configurations));
    }
}
