package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.AccountDeactivationRequest;
import com.godavariskitchen.dto.response.AccountDeactivationResponse;

public interface AccountDeactivationService {

    // ==========================================
    // DEACTIVATE CUSTOMER ACCOUNT
    // ==========================================

    AccountDeactivationResponse deactivateAccount(
            Long customerId,
            AccountDeactivationRequest request
    );
}