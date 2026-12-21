package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.BackupStatus;
import com.godavariskitchen.enums.BackupType;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemBackupResponse {
    private Long id;
    private String backupReference;
    private BackupType backupType;
    private BackupStatus status;
    private Long fileSizeBytes;
    private String storageLocation;
    private String triggeredBy;
    private LocalDateTime createdAt;
}