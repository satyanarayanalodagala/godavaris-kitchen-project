package com.godavariskitchen.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.response.LoyaltyProfileResponse;
import com.godavariskitchen.service.LoyaltyProfileService;

@RestController
@RequestMapping("/api/customer/loyalty")
public class LoyaltyProfileController {

    private final LoyaltyProfileService loyaltyProfileService;

    public LoyaltyProfileController(
            LoyaltyProfileService loyaltyProfileService) {

        this.loyaltyProfileService = loyaltyProfileService;
    }

    @GetMapping("/profile")
    public ResponseEntity<LoyaltyProfileResponse> getLoyaltyProfile(
            Authentication authentication) {

        LoyaltyProfileResponse response =
                loyaltyProfileService.getLoyaltyProfile(
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }
}