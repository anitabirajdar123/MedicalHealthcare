package com.medical.health.dto;

import java.util.Set;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        String username,
        Set<String> roles
) {
}
