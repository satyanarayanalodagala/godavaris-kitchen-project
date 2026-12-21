package com.godavariskitchen.entity;

import com.godavariskitchen.enums.BackupStatus;
import com.godavariskitchen.enums.BackupType;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "system_backups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemBackup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String backupReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BackupType backupType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BackupStatus status;

    @Column(nullable = false)
    private Long fileSizeBytes;

    @Column(length = 255)
    private String storageLocation;

    @Column(length = 120)
    private String triggeredBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}