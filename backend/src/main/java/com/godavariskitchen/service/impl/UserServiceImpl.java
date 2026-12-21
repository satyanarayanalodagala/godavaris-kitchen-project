package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.AdminLoginRequest;
import com.godavariskitchen.dto.request.ChangePasswordRequest;
import com.godavariskitchen.dto.request.CustomerLoginRequest;
import com.godavariskitchen.dto.request.CustomerRegisterRequest;
import com.godavariskitchen.dto.request.UpdateProfileRequest;

import com.godavariskitchen.dto.response.LoginResponse;
import com.godavariskitchen.dto.response.RefreshTokenResult;
import com.godavariskitchen.dto.response.UserResponse;

import com.godavariskitchen.entity.User;

import com.godavariskitchen.enums.Role;

import com.godavariskitchen.repository.UserRepository;

import com.godavariskitchen.security.JwtService;

import com.godavariskitchen.service.AuditLogService;
import com.godavariskitchen.service.EmailVerificationService;
import com.godavariskitchen.service.LoginHistoryService;
import com.godavariskitchen.service.RefreshTokenService;
import com.godavariskitchen.service.UserService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.IOException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import java.time.LocalDateTime;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;


@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {


    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final RefreshTokenService refreshTokenService;

    private final EmailVerificationService emailVerificationService;

    private final LoginHistoryService loginHistoryService;

    private final AuditLogService auditLogService;


    // =========================================================
    // PROFILE PICTURE CONFIGURATION
    // =========================================================

    private static final String PROFILE_PICTURE_DIRECTORY =
            "uploads/profile-pictures";

    private static final String PROFILE_PICTURE_URL_PREFIX =
            "/uploads/profile-pictures/";

    private static final long MAX_PROFILE_PICTURE_SIZE =
            5 * 1024 * 1024; // 5 MB


    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/jpg",
            "image/png",
            "image/webp",
            "application/octet-stream"
    );


    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".jpg",
            ".jpeg",
            ".png",
            ".webp"
    );


    // =========================================================
    // CUSTOMER REGISTRATION
    // =========================================================

    @Override
    @Transactional
    public UserResponse register(CustomerRegisterRequest request) {

        String email =
                request.getEmail()
                        .trim()
                        .toLowerCase();

        String mobileNumber =
                request.getMobileNumber()
                        .trim();


        if (!request.getPassword().equals(
                request.getConfirmPassword())) {

            throw new IllegalArgumentException(
                    "Passwords do not match"
            );
        }


        if (userRepository.existsByEmail(email)) {

            throw new IllegalArgumentException(
                    "Email is already registered"
            );
        }


        if (userRepository.existsByMobileNumber(
                mobileNumber)) {

            throw new IllegalArgumentException(
                    "Mobile number is already registered"
            );
        }


        User user = User.builder()

                .firstName(
                        request.getFirstName()
                                .trim()
                )

                .lastName(
                        request.getLastName()
                                .trim()
                )

                .email(email)

                .mobileNumber(mobileNumber)

                .password(
                        passwordEncoder.encode(
                                request.getPassword()
                        )
                )

                .role(Role.CUSTOMER)

                .active(true)

                .emailVerified(false)

                .failedLoginAttempts(0)

                .accountLocked(false)

                .build();


        User savedUser =
                userRepository.save(user);


        // =====================================================
        // CREATE AND SEND EMAIL VERIFICATION
        // =====================================================

        emailVerificationService
                .createAndSendVerificationEmail(
                        savedUser.getId(),
                        savedUser.getEmail()
                );


        return mapToUserResponse(savedUser);
    }


    // =========================================================
    // CUSTOMER LOGIN
    // =========================================================

    @Override
    @Transactional(
            noRollbackFor = IllegalArgumentException.class
    )
    public LoginResponse login(
            CustomerLoginRequest request,
            Role requiredRole,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {

        return authenticate(
                request.getEmail(),
                request.getPassword(),
                requiredRole,
                rememberMe,
                ipAddress,
                userAgent
        );
    }


    // =========================================================
    // ADMIN LOGIN
    // =========================================================

    @Override
    @Transactional(
            noRollbackFor = IllegalArgumentException.class
    )
    public LoginResponse login(
            AdminLoginRequest request,
            Role requiredRole,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {

        return authenticate(
                request.getEmail(),
                request.getPassword(),
                requiredRole,
                rememberMe,
                ipAddress,
                userAgent
        );
    }


    // =========================================================
    // COMMON AUTHENTICATION
    // =========================================================

    private LoginResponse authenticate(
            String email,
            String rawPassword,
            Role requiredRole,
            boolean rememberMe,
            String ipAddress,
            String userAgent) {


        String normalizedEmail =
                email.trim()
                        .toLowerCase();


        // =====================================================
        // FIND USER
        // =====================================================

        User user =
                userRepository.findByEmail(
                        normalizedEmail
                )
                .orElse(null);


        // =====================================================
        // USER NOT FOUND
        // =====================================================

        if (user == null) {

            auditLogService.log(
                    "LOGIN_FAILED",
                    "USER",
                    null,
                    "Login failed: invalid email or password",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw new IllegalArgumentException(
                    "Invalid email or password"
            );
        }


        // =====================================================
        // ACCOUNT STATUS
        // =====================================================

        if (!Boolean.TRUE.equals(
                user.getActive())) {

            auditLogService.log(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    String.valueOf(user.getId()),
                    "Login failed: account is inactive",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw new IllegalArgumentException(
                    "Account is inactive"
            );
        }


        // =====================================================
        // ACCOUNT LOCK
        // =====================================================

        if (Boolean.TRUE.equals(
                user.getAccountLocked())) {

            LocalDateTime now =
                    LocalDateTime.now();


            if (user.getLockedUntil() != null
                    && !user.getLockedUntil()
                    .isAfter(now)) {

                user.setAccountLocked(false);

                user.setLockedUntil(null);

                user.setFailedLoginAttempts(0);

                user.setUpdatedAt(now);

                userRepository.save(user);

            } else {

                // =============================================
                // RECORD LOGIN HISTORY
                // =============================================

                loginHistoryService.recordFailedLogin(
                        user,
                        ipAddress,
                        userAgent,
                        "Account is temporarily locked"
                );


                // =============================================
                // AUDIT LOG
                // =============================================

                auditLogService.log(
                        user,
                        "LOGIN_FAILED",
                        "USER",
                        String.valueOf(user.getId()),
                        "Login failed: account is temporarily locked",
                        ipAddress,
                        userAgent,
                        "FAILED"
                );


                throw new IllegalArgumentException(
                        "Account is temporarily locked. Please try again later"
                );
            }
        }


        // =====================================================
        // ROLE VALIDATION
        // =====================================================

        if (user.getRole() != requiredRole) {

            auditLogService.log(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    String.valueOf(user.getId()),
                    "Login failed: access denied due to invalid role",
                    ipAddress,
                    userAgent,
                    "FAILED"
            );

            throw new IllegalArgumentException(
                    "Access denied"
            );
        }


        // =====================================================
        // PASSWORD VALIDATION
        // =====================================================

        if (!passwordEncoder.matches(
                rawPassword,
                user.getPassword()
        )) {


            int failedAttempts =
                    user.getFailedLoginAttempts() == null
                            ? 0
                            : user.getFailedLoginAttempts();


            failedAttempts++;


            // =============================================
            // RECORD FAILED LOGIN
            // =============================================

            String failureReason =
                    failedAttempts >= 5
                            ? "Too many failed login attempts"
                            : "Invalid email or password";


            loginHistoryService.recordFailedLogin(
                    user,
                    ipAddress,
                    userAgent,
                    failureReason
            );


            // =============================================
            // AUDIT LOG
            // =============================================

            auditLogService.log(
                    user,
                    "LOGIN_FAILED",
                    "USER",
                    String.valueOf(user.getId()),
                    "Login failed: " + failureReason,
                    ipAddress,
                    userAgent,
                    "FAILED"
            );


            user.setFailedLoginAttempts(
                    failedAttempts
            );

            user.setUpdatedAt(
                    LocalDateTime.now()
            );


            // =============================================
            // LOCK AFTER 5 FAILED ATTEMPTS
            // =============================================

            if (failedAttempts >= 5) {

                user.setAccountLocked(true);

                user.setLockedUntil(
                        LocalDateTime.now()
                                .plusMinutes(15)
                );

                userRepository.save(user);


                throw new IllegalArgumentException(
                        "Too many failed login attempts. Account locked for 15 minutes"
                );
            }


            // =============================================
            // NORMAL INVALID LOGIN
            // =============================================

            userRepository.save(user);


            throw new IllegalArgumentException(
                    "Invalid email or password"
            );
        }


        // =====================================================
        // SUCCESSFUL LOGIN
        // =====================================================

        user.setFailedLoginAttempts(0);

        user.setAccountLocked(false);

        user.setLockedUntil(null);

        user.setUpdatedAt(
                LocalDateTime.now()
        );

        userRepository.save(user);


        // =====================================================
        // RECORD SUCCESSFUL LOGIN
        // =====================================================

        loginHistoryService.recordSuccessfulLogin(
                user,
                ipAddress,
                userAgent
        );


        // =====================================================
        // AUDIT LOG — SUCCESSFUL LOGIN
        // =====================================================

        auditLogService.log(
                user,
                "LOGIN_SUCCESS",
                "USER",
                String.valueOf(user.getId()),
                "User logged in successfully",
                ipAddress,
                userAgent,
                "SUCCESS"
        );


        // =====================================================
        // GENERATE ACCESS TOKEN
        // =====================================================

        String accessToken =
                jwtService.generateToken(
                        user.getEmail()
                );


        // =====================================================
        // CREATE REFRESH TOKEN SESSION
        // =====================================================

        RefreshTokenResult refreshTokenResult =
                refreshTokenService.createSession(
                        user,
                        rememberMe,
                        ipAddress,
                        userAgent
                );


        // =====================================================
        // BUILD RESPONSE
        // =====================================================

        return LoginResponse.builder()

                .accessToken(accessToken)

                .refreshToken(
                        refreshTokenResult.getRefreshToken()
                )

                .tokenType("Bearer")

                .user(
                        mapToUserResponse(user)
                )

                .build();
    }


    // =========================================================
    // CHANGE PASSWORD
    // =========================================================

    @Override
    @Transactional
    public void changePassword(
            String email,
            ChangePasswordRequest request) {

        User user =
                findUserByEmail(email);


        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword()
        )) {

            throw new IllegalArgumentException(
                    "Current password is incorrect"
            );
        }


        if (!request.getNewPassword().equals(
                request.getConfirmPassword()
        )) {

            throw new IllegalArgumentException(
                    "New passwords do not match"
            );
        }


        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword()
        )) {

            throw new IllegalArgumentException(
                    "New password must be different from current password"
            );
        }


        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );


        user.setUpdatedAt(
                LocalDateTime.now()
        );


        userRepository.save(user);


        // =====================================================
        // AUDIT LOG — PASSWORD CHANGED
        // =====================================================

        auditLogService.log(
                user,
                "PASSWORD_CHANGED",
                "USER",
                String.valueOf(user.getId()),
                "User changed password successfully",
                null,
                null,
                "SUCCESS"
        );
    }


    // =========================================================
    // GET USER PROFILE
    // =========================================================

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserProfile(
            String email) {

        User user =
                findUserByEmail(email);


        return mapToUserResponse(user);
    }


    // =========================================================
    // UPDATE USER PROFILE
    // =========================================================

    @Override
    @Transactional
    public UserResponse updateUserProfile(
            String email,
            UpdateProfileRequest request) {

        User user =
                findUserByEmail(email);


        String firstName =
                request.getFirstName().trim();

        String lastName =
                request.getLastName().trim();

        String mobileNumber =
                request.getMobileNumber().trim();


        // =====================================================
        // CHECK MOBILE NUMBER
        // =====================================================

        if (!mobileNumber.equals(
                user.getMobileNumber())
                && userRepository.existsByMobileNumber(
                        mobileNumber)) {

            throw new IllegalArgumentException(
                    "Mobile number is already registered"
            );
        }


        // =====================================================
        // UPDATE PROFILE
        // =====================================================

        user.setFirstName(firstName);

        user.setLastName(lastName);

        user.setMobileNumber(mobileNumber);

        user.setUpdatedAt(
                LocalDateTime.now()
        );


        User updatedUser =
                userRepository.save(user);


        // =====================================================
        // AUDIT LOG — PROFILE UPDATED
        // =====================================================

        auditLogService.log(
                updatedUser,
                "PROFILE_UPDATED",
                "USER",
                String.valueOf(updatedUser.getId()),
                "User profile updated successfully",
                null,
                null,
                "SUCCESS"
        );


        return mapToUserResponse(updatedUser);
    }


    // =========================================================
    // UPLOAD PROFILE PICTURE
    // =========================================================

    @Override
    @Transactional
    public UserResponse uploadProfilePicture(
            String email,
            MultipartFile file) {


        User user =
                findUserByEmail(email);


        // =====================================================
        // VALIDATE FILE
        // =====================================================

        if (file == null || file.isEmpty()) {

            throw new IllegalArgumentException(
                    "Profile picture is required"
            );
        }


        // =====================================================
        // VALIDATE FILE SIZE
        // =====================================================

        if (file.getSize() >
                MAX_PROFILE_PICTURE_SIZE) {

            throw new IllegalArgumentException(
                    "Profile picture size must not exceed 5 MB"
            );
        }


        // =====================================================
        // GET FILE INFORMATION
        // =====================================================

        String contentType =
                file.getContentType();


        String originalFileName =
                file.getOriginalFilename();


        if (originalFileName == null
                || originalFileName.isBlank()) {

            throw new IllegalArgumentException(
                    "Profile picture filename is required"
            );
        }


        // Remove any path supplied by the client.

        String safeOriginalFileName =
                Paths.get(originalFileName)
                        .getFileName()
                        .toString();


        String lowerCaseFileName =
                safeOriginalFileName
                        .toLowerCase(Locale.ROOT);


        // =====================================================
        // VALIDATE EXTENSION
        // =====================================================

        String extension = null;


        for (String allowedExtension :
                ALLOWED_EXTENSIONS) {

            if (lowerCaseFileName.endsWith(
                    allowedExtension)) {

                extension =
                        allowedExtension;

                break;
            }
        }


        if (extension == null) {

            throw new IllegalArgumentException(
                    "Only JPG, JPEG, PNG and WEBP images are allowed"
            );
        }


        // =====================================================
        // VALIDATE CONTENT TYPE
        // =====================================================

        String normalizedContentType =
                contentType == null
                        ? ""
                        : contentType
                                .toLowerCase(Locale.ROOT)
                                .trim();


        if (!normalizedContentType.isBlank()
                && !ALLOWED_CONTENT_TYPES.contains(
                        normalizedContentType)) {

            throw new IllegalArgumentException(
                    "Only JPG, JPEG, PNG and WEBP images are allowed"
            );
        }


        // =====================================================
        // ENSURE EXTENSION AND MIME TYPE MATCH
        // =====================================================

        if ("image/png".equals(
                normalizedContentType)
                && !extension.equals(".png")) {

            throw new IllegalArgumentException(
                    "File extension does not match image type"
            );
        }


        if ("image/webp".equals(
                normalizedContentType)
                && !extension.equals(".webp")) {

            throw new IllegalArgumentException(
                    "File extension does not match image type"
            );
        }


        if (("image/jpeg".equals(
                normalizedContentType)
                || "image/jpg".equals(
                        normalizedContentType))
                && !extension.equals(".jpg")
                && !extension.equals(".jpeg")) {

            throw new IllegalArgumentException(
                    "File extension does not match image type"
            );
        }


        // =====================================================
        // CREATE UPLOAD DIRECTORY
        // =====================================================

        Path uploadDirectory =
                Paths.get(
                        PROFILE_PICTURE_DIRECTORY
                )
                .toAbsolutePath()
                .normalize();


        try {

            Files.createDirectories(
                    uploadDirectory
            );

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to create profile picture directory",
                    exception
            );
        }


        // =====================================================
        // GENERATE UNIQUE FILE NAME
        // =====================================================

        String fileName =
                "user-"
                        + user.getId()
                        + "-"
                        + UUID.randomUUID()
                        + extension;


        Path targetPath =
                uploadDirectory
                        .resolve(fileName)
                        .normalize();


        // =====================================================
        // SECURITY CHECK
        // =====================================================

        if (!targetPath.startsWith(
                uploadDirectory)) {

            throw new IllegalArgumentException(
                    "Invalid profile picture file"
            );
        }


        // =====================================================
        // KEEP OLD PROFILE PICTURE URL
        // =====================================================

        String oldProfilePictureUrl =
                user.getProfilePictureUrl();


        // =====================================================
        // SAVE NEW FILE
        // =====================================================

        try {

            Files.copy(
                    file.getInputStream(),
                    targetPath,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (IOException exception) {

            throw new IllegalStateException(
                    "Unable to save profile picture",
                    exception
            );
        }


        // =====================================================
        // UPDATE DATABASE
        // =====================================================

        String profilePictureUrl =
                PROFILE_PICTURE_URL_PREFIX
                        + fileName;


        user.setProfilePictureUrl(
                profilePictureUrl
        );

        user.setUpdatedAt(
                LocalDateTime.now()
        );


        User updatedUser =
                userRepository.save(user);


        // =====================================================
        // AUDIT LOG — PROFILE PICTURE UPDATED
        // =====================================================

        auditLogService.log(
                updatedUser,
                "PROFILE_PICTURE_UPDATED",
                "USER",
                String.valueOf(updatedUser.getId()),
                "User profile picture updated successfully",
                null,
                null,
                "SUCCESS"
        );


        // =====================================================
        // DELETE OLD FILE
        // =====================================================

        if (oldProfilePictureUrl != null
                && !oldProfilePictureUrl.isBlank()) {

            deleteOldProfilePicture(
                    oldProfilePictureUrl
            );
        }


        return mapToUserResponse(
                updatedUser
        );
    }


    // =========================================================
    // DELETE OLD PROFILE PICTURE
    // =========================================================

    private void deleteOldProfilePicture(
            String oldProfilePictureUrl) {

        if (!oldProfilePictureUrl.startsWith(
                PROFILE_PICTURE_URL_PREFIX)) {

            return;
        }


        String oldFileName =
                oldProfilePictureUrl.substring(
                        PROFILE_PICTURE_URL_PREFIX.length()
                );


        if (oldFileName.isBlank()) {

            return;
        }


        Path uploadDirectory =
                Paths.get(
                        PROFILE_PICTURE_DIRECTORY
                )
                .toAbsolutePath()
                .normalize();


        Path oldFile =
                uploadDirectory
                        .resolve(oldFileName)
                        .normalize();


        // =====================================================
        // SECURITY CHECK
        // =====================================================

        if (!oldFile.startsWith(
                uploadDirectory)) {

            return;
        }


        try {

            Files.deleteIfExists(
                    oldFile
            );

        } catch (IOException exception) {

            System.err.println(
                    "Unable to delete old profile picture: "
                            + exception.getMessage()
            );
        }
    }


    // =========================================================
    // FIND USER BY EMAIL
    // =========================================================

    private User findUserByEmail(
            String email) {

        if (email == null
                || email.isBlank()) {

            throw new IllegalArgumentException(
                    "Email is required"
            );
        }


        String normalizedEmail =
                email.trim()
                        .toLowerCase();


        return userRepository.findByEmail(
                normalizedEmail
        )
        .orElseThrow(() ->
                new IllegalArgumentException(
                        "User not found"
                )
        );
    }


    // =========================================================
    // ENTITY → RESPONSE
    // =========================================================

    private UserResponse mapToUserResponse(
            User user) {

        return UserResponse.builder()

                .id(user.getId())

                .firstName(
                        user.getFirstName()
                )

                .lastName(
                        user.getLastName()
                )

                .email(
                        user.getEmail()
                )

                .mobileNumber(
                        user.getMobileNumber()
                )

                .profilePictureUrl(
                        user.getProfilePictureUrl()
                )

                .role(
                        user.getRole()
                )

                .active(
                        user.getActive()
                )

                .build();
    }
}