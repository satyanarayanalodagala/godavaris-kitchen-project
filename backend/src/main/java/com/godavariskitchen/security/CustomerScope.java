package com.godavariskitchen.security;

import java.util.Objects;
import java.util.Set;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CustomerScope {

    private CustomerScope() {
        // Prevent utility class instantiation
    }

    private static final Set<String> STAFF_ROLES = Set.of(
            "ROLE_ADMIN",
            "ROLE_MANAGER",
            "ROLE_RESTAURANT_MANAGER",
            "ROLE_STAFF"
    );

    // ==========================================
    // GET CURRENT AUTHENTICATED USER
    // ==========================================

    private static Authentication getAuthentication() {

        return SecurityContextHolder
                .getContext()
                .getAuthentication();
    }

    // ==========================================
    // CHECK CUSTOMER ROLE
    // ==========================================

    public static boolean isCustomer() {

        Authentication authentication = getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_CUSTOMER".equals(
                                        authority.getAuthority()
                                )
                        );
    }

    // ==========================================
    // VALIDATE CUSTOMER OWNERSHIP
    // ==========================================

    public static void requireOwner(Long customerId) {

        // Other operations remain protected by
        // existing controller-level role permissions.
        if (!isCustomer()) {
            return;
        }

        Authentication authentication = getAuthentication();

        if (!(authentication.getPrincipal()
                instanceof CustomUserDetails details)
                || details.getUser() == null
                || customerId == null
                || !Objects.equals(
                        details.getUserId(),
                        customerId
                )) {

            throw new AccessDeniedException(
                    "This record does not belong to your account."
            );
        }
    }

    // ==========================================
    // VALIDATE RESTAURANT STAFF PERMISSION
    // ==========================================

    public static void requireStaff() {

        Authentication authentication = getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities()
                        .stream()
                        .noneMatch(authority ->
                                STAFF_ROLES.contains(
                                        authority.getAuthority()
                                )
                        )) {

            throw new AccessDeniedException(
                    "Only authorized restaurant staff can perform this operation."
            );
        }
    }
}