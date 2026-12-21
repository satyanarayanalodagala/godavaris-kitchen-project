package com.godavariskitchen.enums;

public enum PaymentMode {

    // Online payments through Razorpay
    RAZORPAY_UPI,
    RAZORPAY_CARD,
    RAZORPAY_NETBANKING,
    RAZORPAY_WALLET,

    // Offline payments
    CASH_ON_DELIVERY,
    CASH,

    // Restaurant wallet
    STORE_WALLET,

    // Advance and partial payments
    SPLIT_PARTIAL
}