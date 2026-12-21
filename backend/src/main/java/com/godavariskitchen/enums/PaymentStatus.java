package com.godavariskitchen.enums;

public enum PaymentStatus {
    // Dine-In / Legacy Order Billing States
    UNPAID,
    PAID,

    // Module 9: Enterprise Payment & Razorpay Lifecycle States
    CREATED,
    PENDING,
    PARTIALLY_PAID,
    CAPTURED,
    FAILED,
    REFUND_INITIATED,
    PARTIALLY_REFUNDED,
    REFUNDED,
    CANCELLED
}