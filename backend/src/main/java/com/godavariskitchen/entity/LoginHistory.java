package com.godavariskitchen.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "login_history",
        indexes = {
                @Index(
                        name = "idx_login_history_user_id",
                        columnList = "user_id"
                ),
                @Index(
                        name = "idx_login_history_login_time",
                        columnList = "login_time"
                ),
                @Index(
                        name = "idx_login_history_status",
                        columnList = "login_status"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // USER
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(
                    name = "fk_login_history_user"
            )
    )
    private User user;

    // ==========================================
    // LOGIN TIME
    // ==========================================

    @Column(
            name = "login_time",
            nullable = false
    )
    private LocalDateTime loginTime;

    // ==========================================
    // IP ADDRESS
    // ==========================================

    @Column(
            name = "ip_address",
            length = 45
    )
    private String ipAddress;

    // ==========================================
    // USER AGENT / DEVICE INFORMATION
    // ==========================================

    @Column(
            name = "user_agent",
            length = 1000
    )
    private String userAgent;

    // ==========================================
    // LOGIN STATUS
    // ==========================================

    @Column(
            name = "login_status",
            nullable = false,
            length = 20
    )
    private String loginStatus;

    // ==========================================
    // FAILURE REASON
    // ==========================================

    @Column(
            name = "failure_reason",
            length = 255
    )
    private String failureReason;
}