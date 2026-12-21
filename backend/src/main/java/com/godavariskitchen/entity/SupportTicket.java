package com.godavariskitchen.entity;

import java.time.LocalDateTime;

import com.godavariskitchen.enums.TicketCategory;
import com.godavariskitchen.enums.TicketPriority;
import com.godavariskitchen.enums.TicketStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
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
@Table(name = "support_tickets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupportTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String ticketNumber;

    @Column(nullable = false, length = 120)
    private String customerName;

    @Column(nullable = false, length = 150)
    private String customerEmail;

    @Column(length = 20)
    private String customerPhone;

    private Long referenceOrderId;

    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TicketCategory category;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TicketStatus status;

    @Column(length = 100)
    private String assignedTo;

    @Column(length = 150)
    private String assignedStaffEmail;

    @Column(length = 120)
    private String assignedStaffName;

    @Column(columnDefinition = "TEXT")
    private String resolutionNotes;

    @Column(nullable = false)
    private Boolean whatsappUpdatesEnabled;

    @Column(nullable = false)
    private Boolean emailUpdatesEnabled;

    @Column(columnDefinition = "TEXT")
    private String lastNotificationLog;

    private Integer satisfactionRating;

    @Column(columnDefinition = "TEXT")
    private String satisfactionFeedback;

    @Column(nullable = false)
    private Integer reopenedCount;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public boolean isWhatsappUpdatesEnabled() {
        return Boolean.TRUE.equals(this.whatsappUpdatesEnabled);
    }

    public boolean isEmailUpdatesEnabled() {
        return Boolean.TRUE.equals(this.emailUpdatesEnabled);
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.category == null) {
            this.category = TicketCategory.OTHER;
        }
        if (this.status == null) {
            this.status = TicketStatus.OPEN;
        }
        if (this.priority == null) {
            this.priority = TicketPriority.MEDIUM;
        }
        if (this.whatsappUpdatesEnabled == null) {
            this.whatsappUpdatesEnabled = true;
        }
        if (this.emailUpdatesEnabled == null) {
            this.emailUpdatesEnabled = true;
        }
        if (this.reopenedCount == null) {
            this.reopenedCount = 0;
        }
        if (this.orderId == null && this.referenceOrderId != null) {
            this.orderId = this.referenceOrderId;
        }
        if (this.referenceOrderId == null && this.orderId != null) {
            this.referenceOrderId = this.orderId;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}