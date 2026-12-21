package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.BackupType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemBackupRequest {

    @NotNull(message = "Backup type is required")
    private BackupType backupType;

    @Size(max = 255)
    private String storageLocation;
}