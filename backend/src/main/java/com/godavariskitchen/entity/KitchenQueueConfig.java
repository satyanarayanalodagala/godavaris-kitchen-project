package com.godavariskitchen.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "kitchen_queue_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KitchenQueueConfig {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    @Id
    private Long id;

    @Column(nullable = false)
    private Integer maxConcurrentOrders;

    @Column(nullable = false)
    private Integer defaultPrepMinutes;

    @Column(nullable = false)
    private Integer slaTargetMinutes;

    @Column(nullable = false)
    private Boolean acceptingNewOrders;

    @Column(nullable = false)
    private Boolean autoEscalateDelayedOrders;

    @Column(length = 250)
    private String activeShiftRemark;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now(IST_ZONE);
    }
}