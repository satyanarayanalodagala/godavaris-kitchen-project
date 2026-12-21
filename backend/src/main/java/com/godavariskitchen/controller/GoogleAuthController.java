
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.GoogleLoginRequest;
import com.godavariskitchen.dto.request.GoogleRegisterRequest;

import com.godavariskitchen.dto.response.GoogleAuthResponse;

import com.godavariskitchen.service.GoogleAuthenticationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class GoogleAuthController {

    private final GoogleAuthenticationService googleAuthenticationService;


    // =========================================================
    // GOOGLE CUSTOMER LOGIN
    // =========================================================

    @PostMapping("/google-login")
    public ResponseEntity<GoogleAuthResponse> googleLogin(
            @Valid @RequestBody GoogleLoginRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress =
                getClientIpAddress(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");

        GoogleAuthResponse response =
                googleAuthenticationService.authenticate(
                        request.getIdToken(),
                        true,
                        ipAddress,
                        userAgent
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // GOOGLE CUSTOMER REGISTRATION
    // =========================================================

    @PostMapping("/google-register")
    public ResponseEntity<GoogleAuthResponse> googleRegister(
            @Valid @RequestBody GoogleRegisterRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress =
                getClientIpAddress(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");

        GoogleAuthResponse response =
                googleAuthenticationService.register(
                        request.getIdToken(),
                        request.getMobileNumber(),
                        true,
                        ipAddress,
                        userAgent
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // =========================================================
    // CLIENT IP ADDRESS
    // =========================================================

    private String getClientIpAddress(
            HttpServletRequest request) {

        String forwardedFor =
                request.getHeader("X-Forwarded-For");

        if (forwardedFor != null
                && !forwardedFor.isBlank()) {

            return forwardedFor
                    .split(",")[0]
                    .trim();
        }

        String realIp =
                request.getHeader("X-Real-IP");

        if (realIp != null
                && !realIp.isBlank()) {

            return realIp.trim();
        }

        return request.getRemoteAddr();
    }
}
