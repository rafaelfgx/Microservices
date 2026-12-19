package com.company.starter.configuration;

import java.util.List;

public record ConfigurationEvent(List<Configuration> configurations) {
    public static final String STREAM = "configurations";
}
