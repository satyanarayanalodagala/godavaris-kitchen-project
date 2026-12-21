package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentNotificationResponse {

    private Long paymentId;
    private String invoiceNumber;
    private String receiptNumber;
    private String channel; // EMAIL or WHATSAPP
    private String recipient;
    private String deliveryMode; // LIVE_SMTP / LIVE_WHATSAPP_CLOUD / SANDBOX_LOGGED
    private String externalMessageId;
    private Boolean delivered;
    private String messagePreview;

    @JsonFormat(pattern = "dd-MM-yyyy hh:mm:ss a")
    private LocalDateTime sentAt;
}