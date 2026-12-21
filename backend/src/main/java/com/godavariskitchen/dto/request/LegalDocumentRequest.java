package com.godavariskitchen.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LegalDocumentRequest {

    @NotBlank(message = "Policy title is required")
    private String title;

    private String version;
    private LocalDate effectiveDate;

    @NotBlank(message = "Policy content is required")
    private String content;

    private Boolean active;
}