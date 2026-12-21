package com.godavariskitchen.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    // ==========================================
    // SIGNING KEY
    // ==========================================

    private SecretKey getSigningKey() {

        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is not configured");
        }

        return Keys.hmacShaKeyFor(
                secretKey.getBytes(StandardCharsets.UTF_8));
    }

    // ==========================================
    // GENERATE JWT
    // ==========================================

    public String generateToken(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email is required to generate JWT");
        }

        if (jwtExpiration <= 0) {
            throw new IllegalStateException(
                    "JWT expiration must be greater than zero");
        }

        Date now = new Date();

        Date expiration =
                new Date(now.getTime() + jwtExpiration);

        return Jwts.builder()
                .subject(email.trim().toLowerCase())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(getSigningKey())
                .compact();
    }

    // ==========================================
    // EXTRACT USERNAME
    // ==========================================

    public String extractUsername(String token) {

        Claims claims =
                extractAllClaims(token);

        return claims.getSubject();
    }

    // ==========================================
    // EXTRACT CLAIMS
    // ==========================================

    private Claims extractAllClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT token is required");
        }

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    // ==========================================
    // VALIDATE TOKEN
    // ==========================================

    public boolean isTokenValid(
            String token,
            String email) {

        try {

            if (token == null ||
                    token.isBlank() ||
                    email == null ||
                    email.isBlank()) {

                return false;
            }

            Claims claims =
                    extractAllClaims(token);

            String username =
                    claims.getSubject();

            Date expiration =
                    claims.getExpiration();

            if (username == null ||
                    username.isBlank() ||
                    expiration == null) {

                return false;
            }

            return username.equals(
                        email.trim().toLowerCase())
                    && expiration.after(new Date());

        } catch (Exception exception) {

            return false;
        }
    }
}