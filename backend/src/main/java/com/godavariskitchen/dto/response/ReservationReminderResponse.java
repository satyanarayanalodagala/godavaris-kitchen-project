package com.godavariskitchen.dto.response;

import java.time.LocalDate;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationReminderResponse {

    private int totalRemindersProcessed;
    private LocalDate reminderDate;
    private String triggerSession; // "LUNCH" or "DINNER"
    private List<ReminderDetail> reminders;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReminderDetail {
        private Long reservationId;
        private Long customerId;
        private String tableNumber;
        private String reservationDate;
        private String reservationTime; // Formatted 12-hour: "07:30 PM"
        private Integer numberOfGuests;
        private boolean highChairStaged;
        private String reminderMessage;
        private String deliveryStatus; // "SENT"
    }
}