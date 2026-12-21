package com.godavariskitchen.security;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    private final CustomUserDetailsService
            customUserDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            CustomUserDetailsService customUserDetailsService
    ) {

        this.jwtService = jwtService;

        this.customUserDetailsService =
                customUserDetailsService;
    }

    // ==========================================
    // JWT AUTHENTICATION FILTER
    // ==========================================

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader =
                request.getHeader("Authorization");

        // ==========================================
        // NO AUTHORIZATION HEADER
        // ==========================================

        if (authHeader == null
                || authHeader.trim().isEmpty()) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        // ==========================================
        // VALIDATE BEARER TOKEN FORMAT
        // ==========================================

        if (!authHeader.startsWith("Bearer ")) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        // ==========================================
        // EXTRACT JWT TOKEN
        // ==========================================

        String jwt =
                authHeader.substring(7).trim();

        if (jwt.isEmpty()) {

            filterChain.doFilter(
                    request,
                    response
            );

            return;
        }

        try {

            // ==========================================
            // EXTRACT EMAIL FROM JWT
            // ==========================================

            String email =
                    jwtService.extractUsername(jwt);

            // ==========================================
            // CHECK EXISTING AUTHENTICATION
            // ==========================================

            if (email != null
                    && SecurityContextHolder
                            .getContext()
                            .getAuthentication() == null) {

                // LOAD USER FROM DATABASE

                UserDetails userDetails =
                        customUserDetailsService
                                .loadUserByUsername(email);

                // ==========================================
                // VALIDATE ACCOUNT STATUS AND JWT
                // ==========================================

                boolean accountValid =
                        userDetails.isEnabled()
                        && userDetails.isAccountNonLocked()
                        && userDetails.isAccountNonExpired()
                        && userDetails.isCredentialsNonExpired();

                boolean tokenValid =
                        jwtService.isTokenValid(
                                jwt,
                                userDetails.getUsername()
                        );

                // ==========================================
                // AUTHENTICATE VALID ACTIVE USER
                // ==========================================

                if (accountValid && tokenValid) {

                    UsernamePasswordAuthenticationToken
                            authentication =
                            new UsernamePasswordAuthenticationToken(

                                    userDetails,

                                    null,

                                    userDetails.getAuthorities()
                            );

                    authentication.setDetails(

                            new WebAuthenticationDetailsSource()
                                    .buildDetails(request)
                    );

                    SecurityContextHolder
                            .getContext()
                            .setAuthentication(authentication);

                } else {

                    // INVALID OR INACTIVE ACCOUNT

                    SecurityContextHolder.clearContext();
                }
            }

        } catch (Exception exception) {

            // INVALID OR EXPIRED JWT

            SecurityContextHolder.clearContext();
        }

        // ==========================================
        // CONTINUE FILTER CHAIN
        // ==========================================

        filterChain.doFilter(
                request,
                response
        );
    }
}