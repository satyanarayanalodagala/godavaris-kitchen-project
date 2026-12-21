package com.godavariskitchen.controller;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import jakarta.validation.Valid;
import com.godavariskitchen.dto.request.ChangePasswordRequest;
import com.godavariskitchen.dto.response.PaymentTransactionResponse;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.service.PaymentManagementService;
import com.godavariskitchen.service.UserService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRemainingOperationsController {
    private final PaymentTransactionRepository transactions;
    private final PaymentManagementService payments;
    private final UserService users;

    public AdminRemainingOperationsController(PaymentTransactionRepository transactions,
            PaymentManagementService payments, UserService users) {
        this.transactions = transactions;
        this.payments = payments;
        this.users = users;
    }

    @GetMapping("/payment-transactions")
    @Transactional(readOnly = true)
    public List<PaymentTransactionResponse> listTransactions() {
        return transactions.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
            .stream().map(transaction -> payments.getTransactionDetails(transaction.getId())).toList();
    }

    @PutMapping("/change-password")
    public java.util.Map<String, String> changePassword(Authentication authentication,
            @Valid @RequestBody ChangePasswordRequest request) {
        users.changePassword(authentication.getName(), request);
        return java.util.Map.of("message", "Password changed successfully");
    }
}
