package com.godavariskitchen.enums;

public enum KitchenPriority {
    LOW(1),
    NORMAL(2),
    HIGH(3),
    URGENT(4);

    private final int weight;

    KitchenPriority(int weight) {
        this.weight = weight;
    }

    public int getWeight() {
        return weight;
    }
}