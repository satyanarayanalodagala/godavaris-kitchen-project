package com.godavariskitchen.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "audit_logs",
        indexes = {
                @Index(
                        name = "idx_audit_logs_user_id",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_audit_logs_entity_type",
                        columnList = "entity_type"
                ),
                @Index(
                        name = "idx_audit_logs_entity_id",
                        columnList = "entity_id"
                ),
                @Index(
                        name = "idx_audit_logs_status",
                        columnList = "status"
                ),
                @Index(
                        name = "idx_audit_logs_created_at",
                        columnList = "created_at"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            foreignKey = @ForeignKey(
                    name = "fk_audit_logs_user"
            )
    )
    private User user;

    @Column(
            nullable = false,
            length = 100
    )
    private String action;

    @Column(
            name = "entity_type",
            length = 100
    )
    private String entityType;

    @Column(
            name = "entity_id",
            length = 100
    )
    private String entityId;

    @Column(
            length = 1000
    )
    private String description;

    @Column(
            name = "ip_address",
            length = 45
    )
    private String ipAddress;

    @Column(
            name = "user_agent",
            length = 1000
    )
    private String userAgent;

    @Column(
            nullable = false,
            length = 20
    )
    private String status;

    @Column(
            name = "created_at",
            nullable = false
    )
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (status == null) {
            status = "SUCCESS";
        }
    }
}