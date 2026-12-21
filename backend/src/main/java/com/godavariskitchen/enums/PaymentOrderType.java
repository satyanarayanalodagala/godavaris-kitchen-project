package com.godavariskitchen.enums;

public enum PaymentOrderType {
    ONLINE_ORDER,
    HOME_DELIVERY,
    DINE_IN_TABLE,

    // Refers only to the orders table used by cart checkout.
    CHECKOUT_ORDER
}
