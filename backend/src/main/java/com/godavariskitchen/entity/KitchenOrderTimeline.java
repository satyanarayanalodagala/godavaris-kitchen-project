package com.godavariskitchen.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;

import com.godavariskitchen.enums.KitchenOrderStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "kitchen_order_timeline")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KitchenOrderTimeline {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kitchen_ticket_id", nullable = false)
    private KitchenTicket kitchenTicket;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private KitchenOrderStatus status;

    @Column(nullable = false, length = 60)
    private String eventType;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(length = 100)
    private String performedBy;

    @Column(nullable = false)
    private LocalDateTime eventTime;

    @PrePersist
    protected void onCreate() {
        if (this.eventTime == null) {
            this.eventTime = LocalDateTime.now(IST_ZONE);
        }
    }
}