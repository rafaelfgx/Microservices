package com.company.configurationservice.configuration.requests;

import jakarta.validation.constraints.NotBlank;

public record ListConfigurationByGroupRequest(@NotBlank String group) {
}
