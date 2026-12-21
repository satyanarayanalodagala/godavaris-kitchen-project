package com.godavariskitchen.entity;

import com.godavariskitchen.enums.BusinessRuleUnit;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "business_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BusinessRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String ruleKey;

    @Column(nullable = false, length = 120)
    private String ruleName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal numericValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BusinessRuleUnit unit;

    @Column(length = 255)
    private String description;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}