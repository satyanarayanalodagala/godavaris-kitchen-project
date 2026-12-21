package com.godavariskitchen.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import com.godavariskitchen.enums.KitchenOrderStatus;
import com.godavariskitchen.enums.KitchenPriority;
import com.godavariskitchen.enums.KitchenStation;
import com.godavariskitchen.enums.PaymentOrderType;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@org.hibernate.annotations.DynamicUpdate
@Table(name = "kitchen_tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KitchenTicket {

    private static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String kotNumber;

    @Column(nullable = false)
    private Long referenceOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentOrderType orderType;

    @Column(length = 20)
    private String tableNumber;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(length = 20)
    private String customerPhone;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String orderItemsSummary;

    @Column(nullable = false)
    private Integer itemCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private KitchenOrderStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private KitchenPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 35)
    private KitchenStation station;

    @Column(nullable = false)
    private Integer queuePosition;

    @Column(length = 100)
    private String assignedChef;

    @Column(length = 100)
    private String packedBy;

    @Column(length = 100)
    private String servedBy;

    @Column(columnDefinition = "TEXT")
    private String kitchenNotes;

    @Column(nullable = false)
    private Integer estimatedPrepMinutes;

    private LocalDateTime estimatedCompletionAt;

    private LocalDateTime acceptedAt;
    private LocalDateTime preparingStartedAt;
    private LocalDateTime readyAt;
    private LocalDateTime packedAt;
    private LocalDateTime servedAt;
    private LocalDateTime completedAt;

    private Long actualPrepMinutes;

    @Column(nullable = false)
    private Boolean slaBreached;

    @OneToMany(mappedBy = "kitchenTicket", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("eventTime ASC")
    @Builder.Default
    private List<KitchenOrderTimeline> timelineEvents = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(IST_ZONE);
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = KitchenOrderStatus.NEW;
        }
        if (this.priority == null) {
            this.priority = KitchenPriority.NORMAL;
        }
        if (this.station == null) {
            this.station = KitchenStation.MAIN_KITCHEN;
        }
        if (this.estimatedPrepMinutes == null || this.estimatedPrepMinutes <= 0) {
            this.estimatedPrepMinutes = 20;
        }
        if (this.estimatedCompletionAt == null) {
            this.estimatedCompletionAt = now.plusMinutes(this.estimatedPrepMinutes);
        }
        if (this.slaBreached == null) {
            this.slaBreached = false;
        }
        if (this.queuePosition == null) {
            this.queuePosition = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(IST_ZONE);
    }
}