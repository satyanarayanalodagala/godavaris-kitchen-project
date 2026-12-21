package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.ChangePasswordRequest;
import com.godavariskitchen.dto.request.CustomerLoginRequest;
import com.godavariskitchen.dto.request.CustomerRegisterRequest;
import com.godavariskitchen.dto.request.ForgotPasswordRequest;
import com.godavariskitchen.dto.request.RefreshTokenRequest;
import com.godavariskitchen.dto.request.ResetPasswordRequest;
import com.godavariskitchen.dto.request.UpdateProfileRequest;

import com.godavariskitchen.dto.response.CustomerDashboardResponse;
import com.godavariskitchen.dto.response.LoginHistoryResponse;
import com.godavariskitchen.dto.response.LoginResponse;
import com.godavariskitchen.dto.response.RefreshTokenResult;
import com.godavariskitchen.dto.response.UserResponse;
import com.godavariskitchen.dto.response.UserSessionResponse;

import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.UserSession;
import com.godavariskitchen.enums.Role;

import com.godavariskitchen.repository.UserRepository;

import com.godavariskitchen.security.JwtService;

import com.godavariskitchen.service.CustomerDashboardService;
import com.godavariskitchen.service.LoginHistoryService;
import com.godavariskitchen.service.PasswordResetService;
import com.godavariskitchen.service.RefreshTokenService;
import com.godavariskitchen.service.SessionManagementService;
import com.godavariskitchen.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/customer")
@RequiredArgsConstructor
public class CustomerController {

    private final UserService userService;

    private final PasswordResetService passwordResetService;

    private final RefreshTokenService refreshTokenService;

    private final SessionManagementService sessionManagementService;

    private final JwtService jwtService;

    private final LoginHistoryService loginHistoryService;

    private final UserRepository userRepository;

    private final CustomerDashboardService customerDashboardService;


    // =========================================================
    // CUSTOMER REGISTRATION
    // =========================================================

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @Valid @RequestBody CustomerRegisterRequest request) {

        UserResponse response =
                userService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }


    // =========================================================
    // CUSTOMER LOGIN
    // =========================================================

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody CustomerLoginRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress =
                getClientIpAddress(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");

        LoginResponse response =
                userService.login(
                        request,
                        Role.CUSTOMER,
                        request.isRememberMe(),
                        ipAddress,
                        userAgent
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // REFRESH TOKEN
    // =========================================================

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refreshToken(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress =
                getClientIpAddress(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");

        RefreshTokenResult result =
                refreshTokenService.rotateSession(
                        request.getRefreshToken(),
                        ipAddress,
                        userAgent
                );

        UserSession session =
                result.getSession();

        User user =
                session.getUser();

        String newAccessToken =
                jwtService.generateToken(
                        user.getEmail()
                );

        UserResponse userResponse =
                userService.getUserProfile(
                        user.getEmail()
                );

        LoginResponse response =
                LoginResponse.builder()
                        .accessToken(newAccessToken)
                        .refreshToken(
                                result.getRefreshToken()
                        )
                        .tokenType("Bearer")
                        .user(userResponse)
                        .build();

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // LOGOUT
    // =========================================================

    @PostMapping("/logout")
    public ResponseEntity<String> logout(
            @Valid @RequestBody RefreshTokenRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        // -----------------------------------------------------
        // GET CLIENT INFORMATION
        // -----------------------------------------------------

        String ipAddress =
                getClientIpAddress(httpRequest);

        String userAgent =
                httpRequest.getHeader("User-Agent");


        // -----------------------------------------------------
        // GET CURRENT USER
        // -----------------------------------------------------

        User user =
                userRepository.findByEmail(
                        authentication.getName()
                ).orElse(null);


        // -----------------------------------------------------
        // REVOKE REFRESH TOKEN SESSION
        // -----------------------------------------------------

        refreshTokenService.revokeSession(
                request.getRefreshToken()
        );


        // -----------------------------------------------------
        // RESPONSE
        // -----------------------------------------------------

        return ResponseEntity.ok(
                "Logout successful"
        );
    }


    // =========================================================
    // CUSTOMER DASHBOARD
    // =========================================================

    @GetMapping("/dashboard")
    public ResponseEntity<CustomerDashboardResponse> getCustomerDashboard(
            Authentication authentication) {

        CustomerDashboardResponse response =
                customerDashboardService.getCustomerDashboard(
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordResetService.forgotPassword(
                request.getEmail()
        );

        return ResponseEntity.ok(
                "If an account exists with this email, " +
                "a password reset link has been sent."
        );
    }


    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.resetPassword(
                request
        );

        return ResponseEntity.ok(
                "Password reset successful"
        );
    }


    // =========================================================
    // CHANGE PASSWORD
    // =========================================================

    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(
            Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request) {

        userService.changePassword(
                authentication.getName(),
                request
        );

        return ResponseEntity.ok(
                "Password changed successfully"
        );
    }


    // =========================================================
    // GET CUSTOMER PROFILE
    // =========================================================

    @GetMapping("/profile")
    public ResponseEntity<UserResponse> getProfile(
            Authentication authentication) {

        UserResponse response =
                userService.getUserProfile(
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // UPDATE CUSTOMER PROFILE
    // =========================================================

    @PutMapping("/profile")
    public ResponseEntity<UserResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        UserResponse response =
                userService.updateUserProfile(
                        authentication.getName(),
                        request
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // UPLOAD PROFILE PICTURE
    // =========================================================

    @PostMapping(
            value = "/profile/picture",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<UserResponse> uploadProfilePicture(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {

        UserResponse response =
                userService.uploadProfilePicture(
                        authentication.getName(),
                        file
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // LOGIN HISTORY
    // =========================================================

    @GetMapping("/login-history")
    public ResponseEntity<Page<LoginHistoryResponse>>
    getLoginHistory(
            Authentication authentication,
            @RequestParam(
                    defaultValue = "0"
            ) int page,
            @RequestParam(
                    defaultValue = "10"
            ) int size) {

        // -----------------------------------------------------
        // VALIDATE PAGE
        // -----------------------------------------------------

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }


        // -----------------------------------------------------
        // VALIDATE PAGE SIZE
        // -----------------------------------------------------

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }


        // -----------------------------------------------------
        // CREATE PAGINATION
        // -----------------------------------------------------

        Pageable pageable =
                PageRequest.of(
                        page,
                        size
                );


        // -----------------------------------------------------
        // GET CURRENT USER'S LOGIN HISTORY
        // -----------------------------------------------------

        Page<LoginHistoryResponse> response =
                loginHistoryService.getLoginHistory(
                        authentication.getName(),
                        pageable
                );

        return ResponseEntity.ok(response);
    }


    // =========================================================
    // GET ALL USER SESSIONS
    // =========================================================

    @GetMapping("/sessions")
    public ResponseEntity<List<UserSessionResponse>> getSessions(
            Authentication authentication,
            @RequestHeader(
                    value = "X-Refresh-Token",
                    required = false
            ) String currentRefreshToken) {

        List<UserSessionResponse> sessions =
                sessionManagementService.getUserSessions(
                        authentication.getName(),
                        currentRefreshToken
                );

        return ResponseEntity.ok(sessions);
    }


    // =========================================================
    // REVOKE ONE SESSION
    // =========================================================

    @DeleteMapping("/sessions/{sessionId:\\d+}")
    public ResponseEntity<String> revokeSession(
            @PathVariable Long sessionId,
            Authentication authentication) {

        sessionManagementService.revokeSession(
                authentication.getName(),
                sessionId
        );

        return ResponseEntity.ok(
                "Session revoked successfully"
        );
    }


    // =========================================================
    // REVOKE ALL OTHER SESSIONS
    // =========================================================

    @DeleteMapping("/sessions/others")
    public ResponseEntity<String> revokeAllOtherSessions(
            Authentication authentication,
            @RequestHeader(
                    value = "X-Refresh-Token",
                    required = false
            ) String currentRefreshToken) {

        sessionManagementService.revokeAllOtherSessions(
                authentication.getName(),
                currentRefreshToken
        );

        return ResponseEntity.ok(
                "All other sessions revoked successfully"
        );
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