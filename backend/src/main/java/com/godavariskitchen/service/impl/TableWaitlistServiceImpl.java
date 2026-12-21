package com.godavariskitchen.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.ReserveTableRequest;
import com.godavariskitchen.dto.request.WaitlistRequest;
import com.godavariskitchen.dto.response.ReserveTableResponse;
import com.godavariskitchen.dto.response.WaitlistResponse;
import com.godavariskitchen.entity.TableWaitlist;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.enums.WaitlistStatus;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.TableWaitlistRepository;
import com.godavariskitchen.service.ReserveTableService;
import com.godavariskitchen.service.TableWaitlistService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class TableWaitlistServiceImpl implements TableWaitlistService {

    private final TableWaitlistRepository waitlistRepository;
    private final ReserveTableService reserveTableService;

    private static final DateTimeFormatter INDIAN_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private static final int MINUTES_PER_QUEUE_SLOT = 15;

    @Override
    public WaitlistResponse joinWaitlist(WaitlistRequest request) {

        LocalDate date = request.getRequestedDate();
        LocalTime time = request.getRequestedTime();

        if (date.isEqual(LocalDate.now()) && time.isBefore(LocalTime.now())) {
            throw new IllegalArgumentException("Cannot join waitlist for a past time slot today");
        }

        boolean isLunch = !time.isBefore(LocalTime.of(12, 0)) && !time.isAfter(LocalTime.of(15, 30));
        boolean isDinner = !time.isBefore(LocalTime.of(19, 0)) && !time.isAfter(LocalTime.of(22, 30));

        if (!isLunch && !isDinner) {
            throw new IllegalArgumentException(
                    "Requested waitlist time must be within dining hours: Lunch (12:00 PM - 03:30 PM) or Dinner (07:00 PM - 10:30 PM)");
        }

        int adults = (request.getAdults() != null && request.getAdults() > 0)
                ? request.getAdults()
                : (request.getNumberOfGuests() != null ? request.getNumberOfGuests() : 2);
        int children = (request.getChildren() != null) ? request.getChildren() : 0;
        int totalGuests = adults + children;

        TableType type = (request.getTableType() != null) ? request.getTableType() : TableType.STANDARD;

        TableWaitlist waitlist = TableWaitlist.builder()
                .customerId(request.getCustomerId())
                .customerName(request.getCustomerName())
                .customerPhone(request.getCustomerPhone())
                .tableType(type)
                .requestedDate(date)
                .requestedTime(time)
                .numberOfGuests(totalGuests)
                .adults(adults)
                .children(children)
                .specialRequest(request.getSpecialRequest())
                .status(WaitlistStatus.WAITING)
                .build();

        TableWaitlist saved = waitlistRepository.save(waitlist);
        waitlistRepository.flush();

        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public WaitlistResponse getWaitlistById(Long id) {
        TableWaitlist entry = waitlistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Waitlist entry not found with ID: " + id));
        return mapToResponse(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitlistResponse> getWaitlistByDate(LocalDate date) {
        LocalDate queryDate = (date != null) ? date : LocalDate.now();
        return waitlistRepository.findByRequestedDateAndStatusOrderByCreatedAtAsc(queryDate, WaitlistStatus.WAITING)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitlistResponse> getCustomerWaitlist(Long customerId) {
        return waitlistRepository.findByCustomerIdOrderByRequestedDateDesc(customerId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public WaitlistResponse cancelWaitlist(Long id) {
        TableWaitlist entry = waitlistRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Waitlist entry not found with ID: " + id));

        if (entry.getStatus() == WaitlistStatus.CANCELLED) {
            throw new IllegalStateException("Waitlist entry is already cancelled");
        }
        if (entry.getStatus() == WaitlistStatus.CONVERTED) {
            throw new IllegalStateException("Cannot cancel an entry that was already converted to a reservation");
        }

        entry.setStatus(WaitlistStatus.CANCELLED);
        entry.setUpdatedAt(LocalDateTime.now());
        TableWaitlist updated = waitlistRepository.save(entry);
        waitlistRepository.flush();

        WaitlistResponse response = mapToResponse(updated);
        response.setMessage("Waitlist entry #" + id + " has been cancelled.");
        return response;
    }

    @Override
    public ReserveTableResponse promoteWaitlistToReservation(Long waitlistId) {
        TableWaitlist entry = waitlistRepository.findById(waitlistId)
                .orElseThrow(() -> new ResourceNotFoundException("Waitlist entry not found with ID: " + waitlistId));

        if (entry.getStatus() != WaitlistStatus.WAITING) {
            throw new IllegalStateException("Only WAITING entries can be promoted. Current status: " + entry.getStatus());
        }

        ReserveTableRequest reservationRequest = ReserveTableRequest.builder()
                .customerId(entry.getCustomerId())
                .tableType(entry.getTableType())
                .reservationDate(entry.getRequestedDate())
                .reservationTime(entry.getRequestedTime())
                .adults(entry.getAdults())
                .children(entry.getChildren())
                .numberOfGuests(entry.getNumberOfGuests())
                .specialRequest("[Promoted from Waitlist #" + waitlistId + "] " + (entry.getSpecialRequest() != null ? entry.getSpecialRequest() : ""))
                .build();

        ReserveTableResponse reservationResponse = reserveTableService.createReserveTable(reservationRequest);

        entry.setStatus(WaitlistStatus.CONVERTED);
        entry.setConvertedReservationId(reservationResponse.getId());
        entry.setUpdatedAt(LocalDateTime.now());
        waitlistRepository.save(entry);
        waitlistRepository.flush();

        return reservationResponse;
    }

    private WaitlistResponse mapToResponse(TableWaitlist entry) {
        String displayTime = (entry.getRequestedTime() != null)
                ? entry.getRequestedTime().format(INDIAN_TIME_FORMATTER)
                : null;
        String mealSession = (entry.getRequestedTime() != null && entry.getRequestedTime().getHour() < 17)
                ? "LUNCH"
                : "DINNER";

        int prior = 0;
        int queuePos = 1;
        int estWait = 0;

        if (entry.getStatus() == WaitlistStatus.WAITING) {
            prior = waitlistRepository.countPriorWaiters(entry.getRequestedDate(), entry.getCreatedAt());
            queuePos = prior + 1;
            estWait = queuePos * MINUTES_PER_QUEUE_SLOT;
        }

        boolean highChair = entry.getChildren() != null && entry.getChildren() > 0;

        String msg = (entry.getStatus() == WaitlistStatus.WAITING)
                ? "Added to waitlist at position #" + queuePos + ". Estimated wait: " + estWait + " mins."
                : "Waitlist status: " + entry.getStatus();

        return WaitlistResponse.builder()
                .id(entry.getId())
                .customerId(entry.getCustomerId())
                .customerName(entry.getCustomerName())
                .customerPhone(entry.getCustomerPhone())
                .tableType(entry.getTableType())
                .requestedDate(entry.getRequestedDate())
                .requestedTime(entry.getRequestedTime())
                .displayTime(displayTime)
                .mealSession(mealSession)
                .numberOfGuests(entry.getNumberOfGuests())
                .adults(entry.getAdults())
                .children(entry.getChildren())
                .highChairStaged(highChair)
                .status(entry.getStatus())
                .queuePosition(entry.getStatus() == WaitlistStatus.WAITING ? queuePos : null)
                .estimatedWaitMinutes(entry.getStatus() == WaitlistStatus.WAITING ? estWait : null)
                .convertedReservationId(entry.getConvertedReservationId())
                .specialRequest(entry.getSpecialRequest())
                .message(msg)
                .createdAt(entry.getCreatedAt())
                .updatedAt(entry.getUpdatedAt())
                .build();
    }
}