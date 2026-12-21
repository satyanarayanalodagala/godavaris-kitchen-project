package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.ReservationRequest;
import com.godavariskitchen.dto.response.ReservationResponse;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.ReservationService;
import com.godavariskitchen.service.WhatsAppService;

@Service
public class ReservationServiceImpl implements ReservationService {

    private static final Logger log =
            LoggerFactory.getLogger(ReservationServiceImpl.class);

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final WhatsAppService whatsAppService;
    private final ReservationSyncService sync;
    private final com.godavariskitchen.service.ReserveTableService reserveTableService;

    public ReservationServiceImpl(
            ReservationRepository reservationRepository,
            UserRepository userRepository,
            EmailService emailService,
            WhatsAppService whatsAppService, ReservationSyncService sync,
            com.godavariskitchen.service.ReserveTableService reserveTableService) {

        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.whatsAppService = whatsAppService;
        this.sync = sync;
        this.reserveTableService = reserveTableService;
    }

    // ==========================================
    // CREATE RESERVATION
    // Feature #248 - Email
    // Feature #251 - WhatsApp
    // ==========================================

    @Override
    @Transactional
    public ReservationResponse createReservation(
            Long customerId,
            ReservationRequest request) {

        sync.requireAvailable(customerId, request.getReservationDate(), null, null);

        LocalDateTime now = LocalDateTime.now();

        Reservation reservation = Reservation.builder()
                .customerId(customerId)
                .reservationDate(request.getReservationDate())
                .numberOfGuests(request.getNumberOfGuests())
                .status(ReservationStatus.PENDING)
                .specialRequest(request.getSpecialRequest())
                .createdAt(now)
                .updatedAt(now)
                .build();

        Reservation savedReservation =
                reservationRepository.save(reservation);
        sync.upsertPending(savedReservation);

        // FIND CUSTOMER

        User customer =
                userRepository.findById(customerId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Customer not found"));

        // SEND RESERVATION CONFIRMATION EMAIL

        emailService.sendReservationConfirmationEmail(
                customer.getEmail(),
                savedReservation.getId().toString());

        // SEND RESERVATION CONFIRMATION WHATSAPP

        String whatsappMessage =
                "Namaste " + customer.getFirstName() + "!\n\n"
                + "Your reservation at Godavari's Kitchen has been created.\n\n"
                + "Reservation ID: " + savedReservation.getId() + "\n"
                + "Reservation Date: "
                + savedReservation.getReservationDate() + "\n"
                + "Number of Guests: "
                + savedReservation.getNumberOfGuests() + "\n"
                + "Status: " + savedReservation.getStatus() + "\n\n"
                + "Your reservation is pending confirmation from our restaurant team.\n"
                + "Thank you for choosing Godavari's Kitchen!";

        try {

            whatsAppService.sendTextMessage(
                    customer.getMobileNumber(),
                    whatsappMessage);

        } catch (Exception exception) {

            log.error(
                    "Reservation WhatsApp notification failed for reservation ID {}",
                    savedReservation.getId(),
                    exception);
        }

        return ReservationResponse.fromEntity(savedReservation);
    }

    // ==========================================
    // GET RESERVATION
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse getReservation(Long id) {

        Reservation reservation =
                reservationRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Reservation not found"));

        return ReservationResponse.fromEntity(reservation);
    }

    // ==========================================
    // GET CUSTOMER RESERVATIONS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<ReservationResponse> getCustomerReservations(
            Long customerId) {

        return reservationRepository
                .findByCustomerId(customerId)
                .stream()
                .map(ReservationResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // UPDATE RESERVATION
    // ==========================================

    @Override
    @Transactional
    public ReservationResponse updateReservation(
            Long id,
            Long customerId,
            ReservationRequest request) {

        Reservation reservation =
                reservationRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Reservation not found"));

        // OWNERSHIP VALIDATION

        validateOwnership(reservation, customerId);

        // STATUS VALIDATION

        if (reservation.getStatus()
                == ReservationStatus.CANCELLED) {

            throw new RuntimeException(
                    "Cancelled reservation cannot be updated");
        }

        if (reservation.getStatus()
                == ReservationStatus.COMPLETED) {

            throw new RuntimeException(
                    "Completed reservation cannot be updated");
        }

        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Only pending reservations can be edited. Contact the restaurant to change confirmed bookings.");
        }

        // Exclude this booking and its linked admin copy from duplicate checks.
        sync.requireAvailable(customerId, request.getReservationDate(), id, null);

        // UPDATE RESERVATION DETAILS

        reservation.setReservationDate(
                request.getReservationDate());

        reservation.setNumberOfGuests(
                request.getNumberOfGuests());

        reservation.setSpecialRequest(
                request.getSpecialRequest());

        reservation.setUpdatedAt(LocalDateTime.now());

        Reservation updatedReservation =
                reservationRepository.save(reservation);

        sync.upsertPending(updatedReservation);
        return ReservationResponse.fromEntity(
                updatedReservation);
    }

    // ==========================================
    // CANCEL RESERVATION
    // ==========================================

    @Override
    @Transactional
    public void cancelReservation(
            Long id,
            Long customerId) {

        Reservation reservation =
                reservationRepository.findById(id)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Reservation not found"));

        // OWNERSHIP VALIDATION

        validateOwnership(reservation, customerId);

        // ALREADY CANCELLED

        if (reservation.getStatus()
                == ReservationStatus.CANCELLED) {

            throw new RuntimeException(
                    "Reservation is already cancelled");
        }

        // COMPLETED RESERVATION VALIDATION

        if (reservation.getStatus()
                == ReservationStatus.COMPLETED) {

            throw new RuntimeException(
                    "Completed reservation cannot be cancelled");
        }

        // Cancel the linked admin copy too, otherwise it would still block rebooking.
        var linked = sync.findLinked(id);
        if (linked.isPresent() && linked.get().getStatus() != ReservationStatus.CANCELLED) {
            reserveTableService.cancelReserveTable(linked.get().getId());
        }

        // CANCEL RESERVATION

        reservation.setStatus(
                ReservationStatus.CANCELLED);

        reservation.setUpdatedAt(
                LocalDateTime.now());

        reservationRepository.save(reservation);
    }

    // ==========================================
    // OWNERSHIP VALIDATION
    // ==========================================

    private void validateOwnership(
            Reservation reservation,
            Long customerId) {

        if (!reservation.getCustomerId()
                .equals(customerId)) {

            throw new RuntimeException(
                    "You are not allowed to update or cancel this reservation");
        }
    }
}
