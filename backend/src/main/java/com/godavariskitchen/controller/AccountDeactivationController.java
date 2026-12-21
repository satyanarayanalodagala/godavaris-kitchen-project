package com.godavariskitchen.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.AccountDeactivationRequest;
import com.godavariskitchen.dto.response.AccountDeactivationResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.AccountDeactivationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/account")
@RequiredArgsConstructor
public class AccountDeactivationController {

    private final AccountDeactivationService
            accountDeactivationService;

    // ==========================================
    // DEACTIVATE CUSTOMER ACCOUNT
    // ==========================================

    @PostMapping("/deactivate")
    public ResponseEntity<AccountDeactivationResponse>
            deactivateAccount(
                    Authentication authentication,
                    @RequestBody(required = false)
                    AccountDeactivationRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails)
                        authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        AccountDeactivationResponse response =
                accountDeactivationService
                        .deactivateAccount(
                                customerId,
                                request
                        );

        return ResponseEntity.ok(response);
    }
}