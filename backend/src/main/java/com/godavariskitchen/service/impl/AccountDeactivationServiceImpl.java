package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.AccountDeactivationRequest;
import com.godavariskitchen.dto.response.AccountDeactivationResponse;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.AccountDeactivationService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AccountDeactivationServiceImpl
        implements AccountDeactivationService {

    private final UserRepository userRepository;

    // ==========================================
    // DEACTIVATE CUSTOMER ACCOUNT
    // ==========================================

    @Override
    @Transactional
    public AccountDeactivationResponse deactivateAccount(
            Long customerId,
            AccountDeactivationRequest request) {

        // ==========================================
        // VALIDATE CUSTOMER ID
        // ==========================================

        if (customerId == null) {
            throw new IllegalArgumentException(
                    "Customer ID cannot be null"
            );
        }

        // ==========================================
        // FIND CUSTOMER
        // ==========================================

        User user =
                userRepository.findById(customerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Customer not found"
                                )
                        );

        // ==========================================
        // CHECK CURRENT ACCOUNT STATUS
        // ==========================================

        if (!user.getActive()) {
            throw new IllegalArgumentException(
                    "Account is already deactivated"
            );
        }

        // ==========================================
        // DEACTIVATE ACCOUNT
        // ==========================================

        user.setActive(false);

        // ==========================================
        // UPDATE TIMESTAMP
        // ==========================================

        user.setUpdatedAt(
                LocalDateTime.now()
        );

        // ==========================================
        // SAVE CUSTOMER
        // ==========================================

        User updatedUser =
                userRepository.save(user);

        // ==========================================
        // RETURN RESPONSE
        // ==========================================

        return AccountDeactivationResponse.builder()
                .customerId(updatedUser.getId())
                .email(updatedUser.getEmail())
                .active(updatedUser.getActive())
                .message(
                        "Account deactivated successfully"
                )
                .build();
    }
}