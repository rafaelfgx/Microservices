package com.company.authservice.user;

import java.util.UUID;

public record UserResponse(UUID id, String username, String email, boolean emailVerified, boolean enabled) {
}
