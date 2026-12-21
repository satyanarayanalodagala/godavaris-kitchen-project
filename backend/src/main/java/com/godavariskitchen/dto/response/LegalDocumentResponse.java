package com.godavariskitchen.dto.response;

import java.time.Instant;
import java.time.LocalDate;

import com.godavariskitchen.enums.PolicyType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LegalDocumentResponse {

    private Long id;
    private PolicyType policyType;
    private String title;
    private String version;
    private LocalDate effectiveDate;
    private String content;
    private Boolean active;
    private Instant updatedAt;
}