package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.TableType;
import com.godavariskitchen.enums.WaitlistStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WaitlistResponse {

    private Long id;
    private Long customerId;
    private String customerName;
    private String customerPhone;
    private TableType tableType;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate requestedDate;

    @JsonFormat(pattern = "hh:mm a")
    private LocalTime requestedTime;

    private String displayTime; // "07:30 PM"
    private String mealSession; // "LUNCH" / "DINNER"
    private Integer numberOfGuests;
    private Integer adults;
    private Integer children;
    private boolean highChairStaged;
    private WaitlistStatus status;

    private Integer queuePosition;
    private Integer estimatedWaitMinutes;
    private Long convertedReservationId;
    private String specialRequest;
    private String message;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}