package com.godavariskitchen.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemHealthResponse {
    private String status;
    private String databaseStatus;
    private long uptimeSeconds;
    private long totalMemoryMb;
    private long freeMemoryMb;
    private long usedMemoryMb;
    private int availableProcessors;
    private Map<String, Long> entityRecordCounts;
    private LocalDateTime checkedAt;
}