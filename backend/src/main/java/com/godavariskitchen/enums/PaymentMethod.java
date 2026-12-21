package com.godavariskitchen.enums;

public enum PaymentMethod {
    CASH_ON_DELIVERY,
    UPI,
    CARD,
    NET_BANKING,

    // Mandatory online advance with remaining balance collected on delivery.
    RAZORPAY_ADVANCE_COD
}