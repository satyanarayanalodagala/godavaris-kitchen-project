package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.response.CustomerDashboardResponse;
import com.godavariskitchen.dto.response.MenuResponse;
import com.godavariskitchen.dto.response.ReservationResponse;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.CustomerDashboardService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerDashboardServiceImpl
        implements CustomerDashboardService {

    private final UserRepository userRepository;

    private final ReservationRepository reservationRepository;

    private final MenuRepository menuRepository;


    @Override
    public CustomerDashboardResponse getCustomerDashboard(
            String email) {

        // ==========================================
        // GET CUSTOMER
        // ==========================================

        User customer =
                userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Customer not found"
                                )
                        );

        Long customerId = customer.getId();

        LocalDateTime now =
                LocalDateTime.now();


        // ==========================================
        // RESERVATION COUNTS
        // ==========================================

        long totalReservations =
                reservationRepository
                        .countByCustomerId(customerId);


        // Only PENDING and CONFIRMED reservations
        // should be considered upcoming.

        List<ReservationStatus> upcomingStatuses =
                List.of(
                        ReservationStatus.PENDING,
                        ReservationStatus.CONFIRMED
                );

        long upcomingReservations =
                reservationRepository
                        .countByCustomerIdAndReservationDateAfterAndStatusIn(
                                customerId,
                                now,
                                upcomingStatuses
                        );


        long completedReservations =
                reservationRepository
                        .countByCustomerIdAndStatus(
                                customerId,
                                ReservationStatus.COMPLETED
                        );


        long cancelledReservations =
                reservationRepository
                        .countByCustomerIdAndStatus(
                                customerId,
                                ReservationStatus.CANCELLED
                        );


        // ==========================================
        // RECENT RESERVATIONS
        // ==========================================

        List<ReservationResponse> recentReservations =
                reservationRepository
                        .findTop5ByCustomerIdOrderByCreatedAtDesc(
                                customerId
                        )
                        .stream()
                        .map(ReservationResponse::fromEntity)
                        .toList();


        // ==========================================
        // FEATURED MENU ITEMS
        // ==========================================

        List<MenuResponse> featuredMenuItems =
                menuRepository
                        .findBySignatureTrueAndActiveTrueAndAvailableTrue()
                        .stream()
                        .map(MenuResponse::fromEntity)
                        .toList();


        // ==========================================
        // BUILD DASHBOARD RESPONSE
        // ==========================================

        return CustomerDashboardResponse.builder()

                // Customer information
                .customerId(customer.getId())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .email(customer.getEmail())
                .mobileNumber(customer.getMobileNumber())
                .profilePictureUrl(
                        customer.getProfilePictureUrl()
                )
                .emailVerified(
                        customer.getEmailVerified()
                )
                .active(
                        customer.getActive()
                )
                .memberSince(
                        customer.getCreatedAt()
                )

                // Reservation statistics
                .totalReservations(
                        totalReservations
                )
                .upcomingReservations(
                        upcomingReservations
                )
                .completedReservations(
                        completedReservations
                )
                .cancelledReservations(
                        cancelledReservations
                )

                // Recent reservations
                .recentReservations(
                        recentReservations
                )

                // Featured menu
                .featuredMenuItems(
                        featuredMenuItems
                )

                .build();
    }
}