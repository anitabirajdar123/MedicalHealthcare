package com.medical.health.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Read-only helpers for the current security context.
 */
public final class SecurityUtils {

    private static final String SYSTEM_USER = "system";

    private SecurityUtils() {
        // utility class
    }

    /**
     * Resolves the authenticated username for audit attribution.
     *
     * @return the current username, or {@code "system"} for unauthenticated background work such as
     * scheduled jobs
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return SYSTEM_USER;
        }
        String name = authentication.getName();
        return (name == null || name.isBlank()) ? SYSTEM_USER : name;
    }
}
