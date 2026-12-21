package com.godavariskitchen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.godavariskitchen.dto.request.ReservationRequest;
import com.godavariskitchen.dto.response.ReservationResponse;
import com.godavariskitchen.entity.Reservation;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.repository.ReservationRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.EmailService;
import com.godavariskitchen.service.WhatsAppService;
import com.godavariskitchen.service.impl.ReservationServiceImpl;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private WhatsAppService whatsAppService;

    @InjectMocks
    private ReservationServiceImpl reservationService;

    @Test
    void createReservation_shouldSavePendingReservationAndNotify() {
        Long customerId = 1L;
        LocalDateTime reservationTime = LocalDateTime.of(2026, 12, 1, 20, 0);

        ReservationRequest request = new ReservationRequest();
        request.setReservationDate(reservationTime);
        request.setNumberOfGuests(4);
        request.setSpecialRequest("Window table");

        Reservation savedEntity = Reservation.builder()
                .id(101L)
                .customerId(customerId)
                .reservationDate(reservationTime)
                .numberOfGuests(4)
                .status(ReservationStatus.PENDING)
                .specialRequest("Window table")
                .build();

        User customer = new User();
        customer.setId(customerId);
        customer.setEmail("guest@example.com");
        customer.setFirstName("Ramesh");
        customer.setMobileNumber("9876543210");

        when(reservationRepository.save(any(Reservation.class))).thenReturn(savedEntity);
        when(userRepository.findById(customerId)).thenReturn(Optional.of(customer));

        ReservationResponse response = reservationService.createReservation(customerId, request);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals(ReservationStatus.PENDING, response.getStatus());
        verify(reservationRepository, times(1)).save(any(Reservation.class));
        verify(emailService, times(1))
                .sendReservationConfirmationEmail(eq("guest@example.com"), eq("101"));
        verify(whatsAppService, times(1))
                .sendTextMessage(eq("9876543210"), anyString());
    }

    @Test
    void cancelReservation_whenNotOwner_shouldThrowExceptionWithoutSaving() {
        Long reservationId = 50L;
        Long ownerId = 1L;
        Long otherUserId = 2L;

        Reservation existing = Reservation.builder()
                .id(reservationId)
                .customerId(ownerId)
                .status(ReservationStatus.PENDING)
                .build();

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(existing));

        assertThrows(
                RuntimeException.class,
                () -> reservationService.cancelReservation(reservationId, otherUserId));

        verify(reservationRepository, never()).save(any(Reservation.class));
    }

    @Test
    void cancelReservation_whenCompleted_shouldThrowException() {
        Long reservationId = 51L;
        Long customerId = 1L;

        Reservation completed = Reservation.builder()
                .id(reservationId)
                .customerId(customerId)
                .status(ReservationStatus.COMPLETED)
                .build();

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(completed));

        assertThrows(
                RuntimeException.class,
                () -> reservationService.cancelReservation(reservationId, customerId));

        verify(reservationRepository, never()).save(any(Reservation.class));
    }
}