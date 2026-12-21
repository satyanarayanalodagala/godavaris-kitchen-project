package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.godavariskitchen.enums.ReservationStatus;
import com.godavariskitchen.enums.TableType;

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
public class ReserveTableResponse {

    // ==========================================
    // RESERVATION ID
    // ==========================================

    private Long id;
    private Long customerReservationId;

    // ==========================================
    // CUSTOMER
    // ==========================================

    private Long customerId;

    // ==========================================
    // ALLOCATED TABLE (FEATURE #86)
    // ==========================================

    private Long tableId;

    private String tableNumber;

    // ==========================================
    // TABLE TYPE PREFERENCE (FEATURE #85)
    // ==========================================

    private TableType tableType;

    // ==========================================
    // RESERVATION DATE
    // ==========================================

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reservationDate;

    // ==========================================
    // RESERVATION TIME (12-Hour Indian Format: "hh:mm a")
    // ==========================================

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "hh:mm a", locale = "en")
    private LocalTime reservationTime;

    private String displayTime;

    private String mealSession;

    // ==========================================
    // GUEST COUNT BREAKDOWN (FEATURE #90)
    // ==========================================

    private Integer adults;

    private Integer children;

    private Integer numberOfGuests;

    private boolean highChairStaged;

    // ==========================================
    // STATUS
    // ==========================================

    private ReservationStatus status;

    // ==========================================
    // SPECIAL REQUEST & NOTIFICATIONS
    // ==========================================

    private String specialRequest;

    private String confirmationMessage;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    // Explicit getters and setters to ensure compiler resolution
    public Long getTableId() {
        return tableId;
    }

    public void setTableId(Long tableId) {
        this.tableId = tableId;
    }

    public TableType getTableType() {
        return tableType;
    }

    public void setTableType(TableType tableType) {
        this.tableType = tableType;
    }
}