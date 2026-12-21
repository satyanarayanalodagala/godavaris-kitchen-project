package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.AdminLoginRequest;
import com.godavariskitchen.dto.request.ChangePasswordRequest;
import com.godavariskitchen.dto.request.CustomerLoginRequest;
import com.godavariskitchen.dto.request.CustomerRegisterRequest;
import com.godavariskitchen.dto.request.UpdateProfileRequest;
import com.godavariskitchen.dto.response.LoginResponse;
import com.godavariskitchen.dto.response.UserResponse;
import com.godavariskitchen.enums.Role;
import org.springframework.web.multipart.MultipartFile;

public interface UserService {

    // ==========================================
    // CUSTOMER REGISTRATION
    // ==========================================

    UserResponse register(
            CustomerRegisterRequest request
    );

    // ==========================================
    // CUSTOMER LOGIN
    // ==========================================

    LoginResponse login(
            CustomerLoginRequest request,
            Role requiredRole,
            boolean rememberMe,
            String ipAddress,
            String userAgent
    );

    // ==========================================
    // ADMIN LOGIN
    // ==========================================

    LoginResponse login(
            AdminLoginRequest request,
            Role requiredRole,
            boolean rememberMe,
            String ipAddress,
            String userAgent
    );

    // ==========================================
    // USER PROFILE
    // ==========================================

    UserResponse getUserProfile(
            String email
    );

    // ==========================================
    // UPDATE USER PROFILE
    // ==========================================

    UserResponse updateUserProfile(
            String email,
            UpdateProfileRequest request
    );

    // ==========================================
    // UPLOAD PROFILE PICTURE
    // ==========================================

    UserResponse uploadProfilePicture(
            String email,
            MultipartFile file
    );

    // ==========================================
    // CHANGE PASSWORD
    // ==========================================

    void changePassword(
            String email,
            ChangePasswordRequest request
    );
}