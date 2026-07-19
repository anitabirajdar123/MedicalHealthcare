package com.medical.health.utils;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Read-only helpers for the current security context.
 */
public final class SecurityUtils {

    private static final String SYSTEM_USER = "system";
    private static final String ROLE_PREFIX = "ROLE_";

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

    /**
     * Roles held by the current user, with the {@code ROLE_} prefix stripped so callers compare
     * against the role names used in the domain.
     *
     * @return the role names, empty when unauthenticated
     */
    public static Set<String> getCurrentRoles() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Set.of();
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.startsWith(ROLE_PREFIX)
                        ? authority.substring(ROLE_PREFIX.length())
                        : authority)
                .collect(Collectors.toUnmodifiableSet());
    }
}
