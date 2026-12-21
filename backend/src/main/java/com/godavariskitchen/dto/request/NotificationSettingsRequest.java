package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationSettingsRequest {

    @NotNull
    private Boolean emailNotificationsEnabled;

    @NotNull
    private Boolean smsNotificationsEnabled;

    @NotNull
    private Boolean whatsappNotificationsEnabled;

    @NotNull
    private Boolean pushNotificationsEnabled;
}