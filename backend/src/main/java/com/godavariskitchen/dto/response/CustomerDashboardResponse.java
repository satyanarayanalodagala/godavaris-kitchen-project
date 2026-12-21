package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerDashboardResponse {

    // Customer Information
    private Long customerId;
    private String firstName;
    private String lastName;
    private String email;
    private String mobileNumber;
    private String profilePictureUrl;
    private Boolean emailVerified;
    private Boolean active;
    private LocalDateTime memberSince;

    // Reservation Summary
    private Long totalReservations;
    private Long upcomingReservations;
    private Long completedReservations;
    private Long cancelledReservations;

    // Recent Reservations
    private List<ReservationResponse> recentReservations;

    // Featured Menu Items
    private List<MenuResponse> featuredMenuItems;
}