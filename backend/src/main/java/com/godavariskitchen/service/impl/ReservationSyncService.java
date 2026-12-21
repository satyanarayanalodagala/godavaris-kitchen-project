package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.ReserveTable;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.ReserveTableRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReservationSyncService implements ApplicationRunner {

    private final ReservationRepository customers;
    private final ReserveTableRepository dining;
    private final EntityManager entityManager;

    private static final Logger log =
            LoggerFactory.getLogger(ReservationSyncService.class);

    // ==========================================
    // DATE AND TIME FORMAT - 12 HOURS
    // ==========================================

    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd-MM-yyyy hh:mm:ss a",
                    Locale.ENGLISH
            );

    // ==========================================
    // ACTIVE RESERVATION STATUSES
    // ==========================================

    private static final List<ReservationStatus> ACTIVE = List.of(
            ReservationStatus.PENDING,
            ReservationStatus.CONFIRMED,
            ReservationStatus.CHECKED_IN
    );

    private static final String DUPLICATE_MESSAGE =
            "You already have an active reservation for this date and time. "
            + "Please modify or cancel the existing reservation.";

    // ==========================================
    // CHECK DUPLICATE RESERVATIONS
    // ==========================================

    @Transactional
    public void requireAvailable(
            Long customerId,
            LocalDateTime dateTime,
            Long excludedCustomerReservationId,
            Long excludedReserveTableId) {

        if (customerId == null || dateTime == null) {
            throw new IllegalArgumentException(
                    "Customer, reservation date and time are required");
        }

        // Lock customer to prevent concurrent duplicate bookings.

        User customer = entityManager.find(
                User.class,
                customerId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (customer == null) {
            throw new IllegalArgumentException(
                    "Customer not found");
        }

        LocalDateTime start =
                dateTime.truncatedTo(ChronoUnit.MINUTES);

        LocalDateTime end =
                start.plusMinutes(1);

        // ==========================================
        // CHECK CUSTOMER RESERVATION RECORDS
        // ==========================================

        List<Reservation> customerBookings =
                entityManager.createQuery(
                        "SELECT r FROM Reservation r "
                        + "WHERE r.customerId = :customerId "
                        + "AND r.reservationDate >= :start "
                        + "AND r.reservationDate < :end "
                        + "AND r.status IN :statuses",
                        Reservation.class
                )
                .setParameter("customerId", customerId)
                .setParameter("start", start)
                .setParameter("end", end)
                .setParameter("statuses", ACTIVE)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        boolean customerDuplicate =
                customerBookings.stream()
                .anyMatch(r -> !Objects.equals(
                        r.getId(),
                        excludedCustomerReservationId
                ));

        if (customerDuplicate) {
            throw new IllegalArgumentException(
                    DUPLICATE_MESSAGE);
        }

        // ==========================================
        // CHECK RESTAURANT TABLE RESERVATIONS
        // ==========================================

        List<ReserveTable> adminBookings =
                entityManager.createQuery(
                        "SELECT r FROM ReserveTable r "
                        + "WHERE r.customerId = :customerId "
                        + "AND r.reservationDate = :date "
                        + "AND r.reservationTime >= :startTime "
                        + "AND r.status IN :statuses",
                        ReserveTable.class
                )
                .setParameter("customerId", customerId)
                .setParameter("date", start.toLocalDate())
                .setParameter("startTime", start.toLocalTime())
                .setParameter("statuses", ACTIVE)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();

        boolean duplicate = adminBookings.stream()

                .filter(r -> r.getReservationTime() != null)

                .filter(r -> r.getReservationTime()
                        .truncatedTo(ChronoUnit.MINUTES)
                        .equals(start.toLocalTime()))

                .filter(r -> !Objects.equals(
                        r.getId(),
                        excludedReserveTableId
                ))

                .anyMatch(r ->
                        excludedCustomerReservationId == null
                        || !Objects.equals(
                                r.getCustomerReservationId(),
                                excludedCustomerReservationId
                        )
                );

        if (duplicate) {
            throw new IllegalArgumentException(
                    DUPLICATE_MESSAGE);
        }
    }

    // ==========================================
    // SYNCHRONIZE FUTURE PENDING BOOKINGS
    // ON APPLICATION STARTUP
    // ==========================================

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        List<Reservation> pendingReservations =
                customers.findByStatusAndReservationDateAfter(
                        ReservationStatus.PENDING,
                        LocalDateTime.now()
                );

        for (Reservation reservation : pendingReservations) {

            if (dining.findByCustomerReservationId(
                    reservation.getId()).isEmpty()) {

                try {

                    requireAvailable(
                            reservation.getCustomerId(),
                            reservation.getReservationDate(),
                            reservation.getId(),
                            null
                    );

                    upsertPending(reservation);

                } catch (IllegalArgumentException exception) {

                    // Preserve historical records without
                    // creating another duplicate booking.

                    log.warn(
                            "Skipping reservation sync for customer "
                            + "reservation {} at {}: {}",
                            reservation.getId(),
                            reservation.getReservationDate()
                                    .format(DISPLAY_FORMAT),
                            exception.getMessage()
                    );
                }
            }
        }
    }

    // ==========================================
    // FIND LINKED TABLE RESERVATION
    // ==========================================

    public Optional<ReserveTable> findLinked(
            Long customerReservationId) {

        return dining.findByCustomerReservationId(
                customerReservationId
        );
    }

    // ==========================================
    // CUSTOMER RESERVATION TO RESTAURANT
    // CREATE OR UPDATE PENDING BOOKING
    // ==========================================

    @Transactional
    public void upsertPending(Reservation source) {

        if (source.getStatus() != ReservationStatus.PENDING) {

            throw new IllegalStateException(
                    "Only pending bookings can be "
                    + "synchronized from customer");
        }

        ReserveTable target =
                dining.findByCustomerReservationId(source.getId())

                .orElseGet(() -> ReserveTable.builder()

                        .customerReservationId(source.getId())

                        .customerId(source.getCustomerId())

                        .createdAt(source.getCreatedAt())

                        .build());

        // Validate the linked customer.

        if (!Objects.equals(
                target.getCustomerId(),
                source.getCustomerId())) {

            throw new IllegalStateException(
                    "Linked booking customer mismatch");
        }

        // Confirmed and allocated tables cannot be
        // modified through the pending reservation flow.

        if (target.getStatus() != ReservationStatus.PENDING
                || target.getTableId() != null) {

            throw new IllegalStateException(
                    "Booking is already allocated; "
                    + "contact the restaurant");
        }

        target.setReservationDate(
                source.getReservationDate().toLocalDate());

        target.setReservationTime(
                source.getReservationDate().toLocalTime());

        target.setNumberOfGuests(
                source.getNumberOfGuests());

        target.setSpecialRequest(
                source.getSpecialRequest());

        target.setUpdatedAt(
                source.getUpdatedAt());

        dining.save(target);
    }

    // ==========================================
    // RESTAURANT RESERVATION TO CUSTOMER
    // UPDATE EXISTING LINKED RECORD
    // ==========================================

    @Transactional
    public void copyToCustomer(ReserveTable source) {

        copyToCustomer(source, false);
    }

    // ==========================================
    // RESTAURANT RESERVATION TO CUSTOMER
    // CREATE OR UPDATE LINKED RECORD
    // ==========================================

    @Transactional
    public void copyToCustomer(
            ReserveTable source,
            boolean createMissing) {

        // Do not automatically create links
        // for unlinked historical bookings.

        if (source.getCustomerReservationId() == null
                && !createMissing) {
            return;
        }

        Reservation target;

        // Create customer history record
        // for a newly created table reservation.

        if (source.getCustomerReservationId() == null) {

            target = Reservation.builder()

                    .customerId(source.getCustomerId())

                    .createdAt(
                            source.getCreatedAt() == null
                            ? LocalDateTime.now()
                            : source.getCreatedAt()
                    )

                    .build();

        } else {

            target = customers.findById(
                    source.getCustomerReservationId())

                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Linked customer booking not found")
                    );
        }

        // ==========================================
        // VALIDATE LINKED CUSTOMER
        // ==========================================

        if (!Objects.equals(
                target.getCustomerId(),
                source.getCustomerId())) {

            throw new IllegalStateException(
                    "Linked booking customer mismatch");
        }

        LocalDateTime reservationDateTime =
                LocalDateTime.of(
                        source.getReservationDate(),
                        source.getReservationTime()
                );

        // Allow a new reminder when the
        // reservation date or time changes.

        if (!Objects.equals(
                target.getReservationDate(),
                reservationDateTime)) {

            target.setReminderSent(false);
        }

        // ==========================================
        // SYNCHRONIZE RESERVATION INFORMATION
        // ==========================================

        target.setStatus(
                source.getStatus());

        target.setReservationDate(
                reservationDateTime);

        target.setNumberOfGuests(
                source.getNumberOfGuests());

        target.setSpecialRequest(
                source.getSpecialRequest());

        target.setUpdatedAt(
                LocalDateTime.now());

        Reservation saved = customers.save(target);

        // ==========================================
        // SAVE CUSTOMER RESERVATION LINK
        // ==========================================

        if (source.getCustomerReservationId() == null) {

            source.setCustomerReservationId(
                    saved.getId());

            dining.save(source);
        }
    }
}