
package com.godavariskitchen.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;

import com.godavariskitchen.dto.response.GoogleAuthResponse;
import com.godavariskitchen.dto.response.LoginResponse;
import com.godavariskitchen.dto.response.RefreshTokenResult;
import com.godavariskitchen.dto.response.UserResponse;

import com.godavariskitchen.entity.User;

import com.godavariskitchen.enums.Role;

import com.godavariskitchen.repository.UserRepository;

import com.godavariskitchen.security.JwtService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = IllegalArgumentException.class)
public class GoogleAuthenticationService {

    private final GoogleAuthService googleAuthService;

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final LoginHistoryService loginHistoryService;

    private final AuditLogService auditLogService;

    private final SecureRandom secureRandom = new SecureRandom();


    // =========================================================
    // GOOGLE LOGIN
    // =========================================================

    public GoogleAuthResponse authenticate(
            String idToken,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {

        GoogleIdToken.Payload payload =
                verifyToken(idToken, ipAddress, userAgent);

        String email = normalizeEmail(payload.getEmail());

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);


        // -----------------------------------------------------
        // NEW CUSTOMER
        // -----------------------------------------------------

        if (user == null) {

            return GoogleAuthResponse.builder()

                    .registrationRequired(true)

                    .email(email)

                    .firstName(getFirstName(payload))

                    .lastName(getLastName(payload))

                    .profilePictureUrl(
                            getStringClaim(payload, "picture")
                    )

                    .loginResponse(null)

                    .build();
        }


        // -----------------------------------------------------
        // EXISTING CUSTOMER
        // -----------------------------------------------------

        LoginResponse loginResponse =
                completeLogin(
                        user,
                        rememberMe,
                        ipAddress,
                        userAgent,
                        "GOOGLE_LOGIN_SUCCESS"
                );


        return GoogleAuthResponse.builder()

                .registrationRequired(false)

                .email(email)

                .firstName(user.getFirstName())

                .lastName(user.getLastName())

                .profilePictureUrl(user.getProfilePictureUrl())

                .loginResponse(loginResponse)

                .build();
    }


    // =========================================================
    // GOOGLE CUSTOMER REGISTRATION
    // =========================================================

    public GoogleAuthResponse register(
            String idToken,
            String mobileNumber,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {

        GoogleIdToken.Payload payload =
                verifyToken(idToken, ipAddress, userAgent);

        String email = normalizeEmail(payload.getEmail());

        String normalizedMobile = mobileNumber.trim();


        // -----------------------------------------------------
        // CHECK WHETHER EMAIL ALREADY EXISTS
        // -----------------------------------------------------

        User existingUser = userRepository
                .findByEmailIgnoreCase(email)
                .orElse(null);

        if (existingUser != null) {

            // Avoid creating a duplicate account.
            // Complete login using the existing account.

            LoginResponse loginResponse =
                    completeLogin(
                            existingUser,
                            rememberMe,
                            ipAddress,
                            userAgent,
                            "GOOGLE_LOGIN_SUCCESS"
                    );

            return buildSuccessfulResponse(
                    existingUser,
                    loginResponse
            );
        }


        // -----------------------------------------------------
        // CHECK MOBILE NUMBER
        // -----------------------------------------------------

        if (userRepository.existsByMobileNumber(
                normalizedMobile)) {

            auditLogService.log(
                    "GOOGLE_REGISTER_FAILED",
                    "USER",
                    null,
                    "Google registration failed: mobile number already registered",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw new IllegalArgumentException(
                    "Mobile number is already registered"
            );
        }


        // -----------------------------------------------------
        // EXTRACT GOOGLE PROFILE INFORMATION
        // -----------------------------------------------------

        String firstName = getFirstName(payload);

        String lastName = getLastName(payload);

        String profilePictureUrl =
                getStringClaim(payload, "picture");


        // -----------------------------------------------------
        // CREATE SECURE RANDOM PASSWORD
        // -----------------------------------------------------

        String randomPassword =
                generateRandomPassword();


        // -----------------------------------------------------
        // CREATE CUSTOMER ACCOUNT
        // -----------------------------------------------------

        User user = User.builder()

                .firstName(firstName)

                .lastName(lastName)

                .email(email)

                .mobileNumber(normalizedMobile)

                .profilePictureUrl(profilePictureUrl)

                .password(
                        passwordEncoder.encode(randomPassword)
                )

                .role(Role.CUSTOMER)

                .active(true)

                .emailVerified(true)

                .failedLoginAttempts(0)

                .accountLocked(false)

                .createdAt(LocalDateTime.now())

                .updatedAt(LocalDateTime.now())

                .build();


        User savedUser = userRepository.save(user);


        // -----------------------------------------------------
        // CREATE LOGIN SESSION
        // -----------------------------------------------------

        LoginResponse loginResponse =
                completeLogin(
                        savedUser,
                        rememberMe,
                        ipAddress,
                        userAgent,
                        "GOOGLE_REGISTER_SUCCESS"
                );


        return buildSuccessfulResponse(
                savedUser,
                loginResponse
        );
    }


    // =========================================================
    // COMPLETE LOGIN
    // =========================================================

    private LoginResponse completeLogin(
            User user,
            boolean rememberMe,
            String ipAddress,
            String userAgent,
            String auditAction) {


        // -----------------------------------------------------
        // CHECK ACCOUNT STATUS
        // -----------------------------------------------------

        if (!Boolean.TRUE.equals(user.getActive())) {

            logFailedLogin(
                    user,
                    ipAddress,
                    userAgent,
                    "Account is inactive"
            );

            throw new IllegalArgumentException(
                    "Account is inactive"
            );
        }


        // -----------------------------------------------------
        // CHECK ACCOUNT LOCK
        // -----------------------------------------------------

        if (Boolean.TRUE.equals(user.getAccountLocked())) {

            LocalDateTime now = LocalDateTime.now();

            if (user.getLockedUntil() != null
                    && !user.getLockedUntil().isAfter(now)) {

                user.setAccountLocked(false);

                user.setLockedUntil(null);

                user.setFailedLoginAttempts(0);

            } else {

                logFailedLogin(
                        user,
                        ipAddress,
                        userAgent,
                        "Account is temporarily locked"
                );

                throw new IllegalArgumentException(
                        "Account is temporarily locked. Please try again later"
                );
            }
        }


        // -----------------------------------------------------
        // CUSTOMER ROLE VALIDATION
        // -----------------------------------------------------

        if (user.getRole() != Role.CUSTOMER) {

            auditLogService.log(
                    user,
                    "GOOGLE_LOGIN_FAILED",
                    "USER",
                    String.valueOf(user.getId()),
                    "Google login failed: invalid user role",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw new IllegalArgumentException(
                    "Access denied"
            );
        }


        // -----------------------------------------------------
        // UPDATE ACCOUNT SECURITY INFORMATION
        // -----------------------------------------------------

        user.setEmailVerified(true);

        user.setFailedLoginAttempts(0);

        user.setAccountLocked(false);

        user.setLockedUntil(null);

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);


        // -----------------------------------------------------
        // RECORD SUCCESSFUL LOGIN
        // -----------------------------------------------------

        loginHistoryService.recordSuccessfulLogin(
                user,
                ipAddress,
                userAgent
        );


        // -----------------------------------------------------
        // AUDIT LOG
        // -----------------------------------------------------

        auditLogService.log(
                user,
                auditAction,
                "USER",
                String.valueOf(user.getId()),
                "Google authentication successful",
                ipAddress,
                userAgent,
                "SUCCESS"
        );


        // -----------------------------------------------------
        // GENERATE ACCESS TOKEN
        // -----------------------------------------------------

        String accessToken =
                jwtService.generateToken(user.getEmail());


        // -----------------------------------------------------
        // CREATE REFRESH TOKEN SESSION
        // -----------------------------------------------------

        RefreshTokenResult refreshTokenResult =
                refreshTokenService.createSession(
                        user,
                        rememberMe,
                        ipAddress,
                        userAgent
                );


        // -----------------------------------------------------
        // BUILD LOGIN RESPONSE
        // -----------------------------------------------------

        UserResponse userResponse =
                UserResponse.builder()

                        .id(user.getId())

                        .firstName(user.getFirstName())

                        .lastName(user.getLastName())

                        .email(user.getEmail())

                        .mobileNumber(user.getMobileNumber())

                        .profilePictureUrl(
                                user.getProfilePictureUrl()
                        )

                        .role(user.getRole())

                        .active(user.getActive())

                        .build();


        return LoginResponse.builder()

                .accessToken(accessToken)

                .refreshToken(
                        refreshTokenResult.getRefreshToken()
                )

                .tokenType("Bearer")

                .user(userResponse)

                .build();
    }


    // =========================================================
    // BUILD SUCCESSFUL GOOGLE RESPONSE
    // =========================================================

    private GoogleAuthResponse buildSuccessfulResponse(
            User user,
            LoginResponse loginResponse) {

        return GoogleAuthResponse.builder()

                .registrationRequired(false)

                .email(user.getEmail())

                .firstName(user.getFirstName())

                .lastName(user.getLastName())

                .profilePictureUrl(user.getProfilePictureUrl())

                .loginResponse(loginResponse)

                .build();
    }


    // =========================================================
    // VERIFY GOOGLE ID TOKEN
    // =========================================================

    private GoogleIdToken.Payload verifyToken(
            String idToken,
            String ipAddress,
            String userAgent) {

        try {

            return googleAuthService.verifyGoogleToken(idToken);

        } catch (IllegalArgumentException exception) {

            auditLogService.log(
                    "GOOGLE_LOGIN_FAILED",
                    "USER",
                    null,
                    "Google authentication failed: invalid Google ID token",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw exception;
        }
    }


    // =========================================================
    // RECORD FAILED LOGIN
    // =========================================================

    private void logFailedLogin(
            User user,
            String ipAddress,
            String userAgent,
            String reason) {

        loginHistoryService.recordFailedLogin(
                user,
                ipAddress,
                userAgent,
                reason
        );

        auditLogService.log(
                user,
                "GOOGLE_LOGIN_FAILED",
                "USER",
                String.valueOf(user.getId()),
                "Google login failed: " + reason,
                ipAddress,
                userAgent,
                "FAILED"
        );
    }


    // =========================================================
    // EXTRACT FIRST NAME
    // =========================================================

    private String getFirstName(
            GoogleIdToken.Payload payload) {

        String firstName =
                getStringClaim(payload, "given_name");

        if (firstName != null && !firstName.isBlank()) {
            return firstName.trim();
        }

        String fullName =
                getStringClaim(payload, "name");

        if (fullName != null && !fullName.isBlank()) {

            String[] parts = fullName.trim().split("\\s+", 2);

            return parts[0];
        }

        throw new IllegalArgumentException(
                "Google account first name is missing"
        );
    }


    // =========================================================
    // EXTRACT LAST NAME
    // =========================================================

    private String getLastName(
            GoogleIdToken.Payload payload) {

        String lastName =
                getStringClaim(payload, "family_name");

        if (lastName != null && !lastName.isBlank()) {
            return lastName.trim();
        }

        String fullName =
                getStringClaim(payload, "name");

        if (fullName != null && !fullName.isBlank()) {

            String[] parts = fullName.trim().split("\\s+", 2);

            if (parts.length > 1) {
                return parts[1];
            }
        }

        return "";
    }


    // =========================================================
    // GET STRING CLAIM
    // =========================================================

    private String getStringClaim(
            GoogleIdToken.Payload payload,
            String claimName) {

        Object value = payload.get(claimName);

        return value != null
                ? value.toString()
                : null;
    }


    // =========================================================
    // NORMALIZE EMAIL
    // =========================================================

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException(
                    "Google account email is missing"
            );
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }


    // =========================================================
    // GENERATE SECURE RANDOM PASSWORD
    // =========================================================

    private String generateRandomPassword() {

        byte[] randomBytes = new byte[32];

        secureRandom.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }
}
