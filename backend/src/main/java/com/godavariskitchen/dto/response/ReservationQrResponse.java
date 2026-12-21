package com.godavariskitchen.dto.response;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReservationQrResponse {

    private Long reservationId;
    private Long customerId;
    private String tableNumber;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reservationDate;

    private String displayTime;
    private Integer numberOfGuests;
    private String status;
    private String verificationToken;
    private String qrCodeDataUri;
    private String scanVerificationUrl;
}