package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.WhatsAppService;

@Service
public class ReservationReminderService {

    private static final Logger log =
            LoggerFactory.getLogger(ReservationReminderService.class);

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final WhatsAppService whatsAppService;

    public ReservationReminderService(
            ReservationRepository reservationRepository,
            UserRepository userRepository,
            WhatsAppService whatsAppService) {

        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.whatsAppService = whatsAppService;
    }

    // ==========================================
    // AUTOMATIC RESERVATION REMINDERS
    // Feature #252
    // Runs every 5 minutes
    // ==========================================

    @Scheduled(fixedRate = 300000)
    public void sendReservationReminders() {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime reminderStart = now.plusHours(24);

        LocalDateTime reminderEnd =
                reminderStart.plusMinutes(5);

        List<ReservationStatus> excludedStatuses = List.of(
                ReservationStatus.CANCELLED,
                ReservationStatus.COMPLETED
        );

        List<Reservation> reservations =
                reservationRepository
                        .findByReservationDateBetweenAndReminderSentFalseAndStatusNotIn(
                                reminderStart,
                                reminderEnd,
                                excludedStatuses
                        );

        for (Reservation reservation : reservations) {

            try {

                sendReminder(reservation);

            } catch (Exception exception) {

                log.error(
                        "Failed to send reminder for reservation ID: {}",
                        reservation.getId(),
                        exception
                );
            }
        }
    }

    // ==========================================
    // SEND WHATSAPP REMINDER
    // ==========================================

    private void sendReminder(Reservation reservation) {

        User customer = userRepository
                .findById(reservation.getCustomerId())
                .orElse(null);

        if (customer == null) {

            log.warn(
                    "Customer not found for reservation ID: {}",
                    reservation.getId()
            );

            return;
        }

        String mobileNumber = customer.getMobileNumber();

        if (mobileNumber == null || mobileNumber.isBlank()) {

            log.warn(
                    "Customer mobile number missing for reservation ID: {}",
                    reservation.getId()
            );

            return;
        }

        String customerName = customer.getFirstName() == null
                ? "Customer"
                : customer.getFirstName();

        String message =
                "Hello " + customerName + "!\n\n"
                + "This is a friendly reminder from Godavari's Kitchen.\n\n"
                + "Your reservation is scheduled for tomorrow.\n\n"
                + "Reservation ID: " + reservation.getId() + "\n"
                + "Date and Time: " + reservation.getReservationDate() + "\n"
                + "Guests: " + reservation.getNumberOfGuests() + "\n\n"
                + "We look forward to serving you!\n"
                + "Thank you for choosing Godavari's Kitchen.";

        whatsAppService.sendTextMessage(mobileNumber, message);

        // Mark as sent only after successful WhatsApp API call.

        reservation.setReminderSent(true);

        reservationRepository.save(reservation);

        log.info(
                "Reservation reminder sent successfully. Reservation ID: {}",
                reservation.getId()
        );
    }
}