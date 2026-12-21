package com.godavariskitchen.entity;

import com.godavariskitchen.enums.AccessControlRuleType;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "access_control_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessControlRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccessControlRuleType ruleType;

    @Column(nullable = false, length = 120)
    private String targetValue;

    @Column(length = 255)
    private String reason;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    private LocalDateTime expiresAt;

    @Column(length = 120)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}