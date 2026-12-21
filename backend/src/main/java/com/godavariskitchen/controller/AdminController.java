package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.AdminLoginRequest;
import com.godavariskitchen.dto.response.LoginResponse;
import com.godavariskitchen.dto.response.UserResponse;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;

    // ==========================================
    // ADMIN LOGIN
    // ==========================================

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody AdminLoginRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = getClientIpAddress(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");

        LoginResponse response = userService.login(
                request,
                Role.ADMIN,
                request.isRememberMe(),
                ipAddress,
                userAgent
        );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // ADMIN PROFILE
    // ==========================================

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile(
            Authentication authentication) {

        UserResponse response =
                userService.getUserProfile(authentication.getName());

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CLIENT IP ADDRESS
    // ==========================================

    private String getClientIpAddress(HttpServletRequest request) {

        String forwardedFor = request.getHeader("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        String realIp = request.getHeader("X-Real-IP");

        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        return request.getRemoteAddr();
    }
}