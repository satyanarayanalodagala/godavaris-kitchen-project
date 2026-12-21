package com.godavariskitchen.controller;

import com.godavariskitchen.dto.common.ApiResponse;
import com.godavariskitchen.service.EmailVerificationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer")
public class EmailVerificationController {

    private final EmailVerificationService emailVerificationService;

    public EmailVerificationController(
            EmailVerificationService emailVerificationService) {

        this.emailVerificationService =
                emailVerificationService;
    }

    // ==========================================
    // VERIFY CUSTOMER EMAIL
    // ==========================================

    @GetMapping("/verify-email")
    public ResponseEntity<ApiResponse<Void>> verifyEmail(
            @RequestParam String token) {

        try {

            // Verify the email using the verification token
            emailVerificationService.verifyEmail(token);

            // Success response
            ApiResponse<Void> response =
                    ApiResponse.<Void>builder()
                            .success(true)
                            .message(
                                    "Email verification successful")
                            .data(null)
                            .build();

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {

            // Failure response
            ApiResponse<Void> response =
                    ApiResponse.<Void>builder()
                            .success(false)
                            .message(e.getMessage())
                            .data(null)
                            .build();

            return ResponseEntity
                    .badRequest()
                    .body(response);
        }
    }
}