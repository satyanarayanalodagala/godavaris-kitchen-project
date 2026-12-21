package com.godavariskitchen.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MessageTemplateRequest {

    @NotBlank
    @Size(max = 80)
    private String templateCode;

    @Size(max = 150)
    private String templateName;

    @Size(max = 200)
    private String subject;

    @NotBlank
    private String body;

    private Boolean active;
}