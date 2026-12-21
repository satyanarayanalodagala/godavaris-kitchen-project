package com.godavariskitchen.service;

import com.godavariskitchen.dto.response.LoyaltyProfileResponse;

public interface LoyaltyProfileService {

    LoyaltyProfileResponse getLoyaltyProfile(
            String email
    );
}