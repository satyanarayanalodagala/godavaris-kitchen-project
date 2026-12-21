package com.godavariskitchen.dto.response;

import java.time.Instant;

import com.godavariskitchen.enums.TemplateChannel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageTemplateResponse {

    private Long id;
    private TemplateChannel channel;
    private String templateCode;
    private String templateName;
    private String subject;
    private String body;
    private Boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}