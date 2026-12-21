package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.response.LoyaltyProfileResponse;
import com.godavariskitchen.entity.LoyaltyProfile;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.DineInOrderRepository;
import com.godavariskitchen.repository.LoyaltyProfileRepository;
import com.godavariskitchen.repository.PaymentTransactionRepository;
import com.godavariskitchen.service.DiningLoyaltyPolicy;
import com.godavariskitchen.service.LoyaltyProfileService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class LoyaltyProfileServiceImpl
        implements LoyaltyProfileService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final LoyaltyProfileRepository loyaltyProfileRepository;

    private final DineInOrderRepository dineInOrderRepository;

    private final PaymentTransactionRepository paymentTransactionRepository;

    private final EntityManager entityManager;

    // ==========================================
    // GET AND UPDATE CUSTOMER LOYALTY PROFILE
    // ==========================================

    @Override
    public LoyaltyProfileResponse getLoyaltyProfile(
            String email) {

        // ==========================================
        // FIND CUSTOMER WITH DATABASE LOCK
        // ==========================================

        User customer = entityManager.createQuery(
                        "SELECT u FROM User u WHERE u.email = :email",
                        User.class
                )
                .setParameter("email", email)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found"
                        )
                );

        // ==========================================
        // FIND OR CREATE LOYALTY PROFILE
        // ==========================================

        LoyaltyProfile profile =
                loyaltyProfileRepository
                        .findByUser(customer)
                        .orElseGet(() -> {

                            LocalDateTime now =
                                    LocalDateTime.now();

                            LoyaltyProfile newProfile =
                                    LoyaltyProfile.builder()

                                            .user(customer)

                                            .totalPoints(0L)

                                            .availablePoints(0L)

                                            .redeemedPoints(0L)

                                            .diningEarnedPoints(0L)

                                            .tier("BRONZE")

                                            .active(true)

                                            .createdAt(now)

                                            .updatedAt(now)

                                            .build();

                            return loyaltyProfileRepository.save(
                                    newProfile
                            );
                        });

        // ==========================================
        // VALIDATE LOYALTY PROFILE STATUS
        // ==========================================

        if (!Boolean.TRUE.equals(profile.getActive())) {

            return LoyaltyProfileResponse.fromEntity(
                    profile
            );
        }

        Long customerId = customer.getId();

        // ==========================================
        // FETCH CUSTOMER DINING ORDERS
        // ==========================================

        List<DiningLoyaltyPolicy.Bill> bills =
                dineInOrderRepository
                        .findByCustomerIdOrderByCreatedAtDesc(
                                customerId
                        )
                        .stream()
                        .map(order ->
                                new DiningLoyaltyPolicy.Bill(

                                        order.getId(),

                                        order.getCustomerId(),

                                        order.getStatus(),

                                        order.getPaymentStatus(),

                                        order.getSubtotalAmount(),

                                        order.getGrandTotalAmount(),

                                        order.getRemainingBalanceAmount()
                                )
                        )
                        .toList();

        // ==========================================
        // FETCH CUSTOMER PAYMENT TRANSACTIONS
        // ==========================================

        List<DiningLoyaltyPolicy.Settlement> settlements =
                paymentTransactionRepository
                        .findByCustomerIdOrderByCreatedAtDesc(
                                customerId
                        )
                        .stream()
                        .map(transaction ->
                                new DiningLoyaltyPolicy.Settlement(

                                        transaction.getReferenceOrderId(),

                                        transaction.getCustomerId(),

                                        transaction.getOrderType(),

                                        transaction.getStatus(),

                                        transaction.getPaymentMode(),

                                        transaction.getSignatureVerified(),

                                        transaction.getCurrency(),

                                        transaction.getTaxableAmount(),

                                        transaction.getTotalOrderAmount(),

                                        transaction.getAmountPaid(),

                                        transaction.getBalanceDue(),

                                        transaction.getTotalRefundedAmount()
                                )
                        )
                        .toList();

        // ==========================================
        // CALCULATE ELIGIBLE DINING REWARDS
        // ₹10 FOOD SUBTOTAL = 1 LOYALTY POINT
        // ==========================================

        long diningEarned =
                DiningLoyaltyPolicy.earned(
                        customerId,
                        bills,
                        settlements
                );

        // ==========================================
        // RECONCILE EXISTING LOYALTY POINTS
        // PREVENT DUPLICATE REWARDS
        // ==========================================

        DiningLoyaltyPolicy.Balance balance =
                DiningLoyaltyPolicy.reconcile(

                        value(profile.getTotalPoints()),

                        value(profile.getRedeemedPoints()),

                        value(profile.getDiningEarnedPoints()),

                        diningEarned
                );

        // ==========================================
        // UPDATE PROFILE ONLY WHEN VALUES CHANGE
        // ==========================================

        boolean pointsChanged =

                !Objects.equals(
                        profile.getDiningEarnedPoints(),
                        balance.diningEarned()
                )

                || !Objects.equals(
                        profile.getTotalPoints(),
                        balance.total()
                )

                || !Objects.equals(
                        profile.getAvailablePoints(),
                        balance.available()
                );

        if (pointsChanged) {

            profile.setDiningEarnedPoints(
                    balance.diningEarned()
            );

            profile.setTotalPoints(
                    balance.total()
            );

            profile.setAvailablePoints(
                    balance.available()
            );

            profile.setUpdatedAt(
                    LocalDateTime.now()
            );

            profile = loyaltyProfileRepository.save(
                    profile
            );
        }

        // ==========================================
        // RETURN UPDATED LOYALTY PROFILE
        // ==========================================

        return LoyaltyProfileResponse.fromEntity(
                profile
        );
    }

    // ==========================================
    // NULL-SAFE POINT VALUE
    // ==========================================

    private long value(Long points) {

        return points == null
                ? 0L
                : points;
    }
}