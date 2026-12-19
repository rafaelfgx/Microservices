package com.company.starter.mediator;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record IdRequest(@NotNull UUID id) {
}
