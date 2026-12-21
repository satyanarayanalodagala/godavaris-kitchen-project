package com.godavariskitchen.supportchat;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

public enum SupportChatTopic {
    ORDER("Where is my order?", "track my order", "where is my food", "delivery status", "order status", "is my order ready", "when will my food arrive", "order tracking", "where is my order", "when will my order arrive", "has my order been delivered", "track order", "where is my delivery", "order eta"),
    PAYMENT("How much have I paid, and what is my remaining balance?", "remaining balance", "amount paid", "payment status", "outstanding bill", "how much do i still need to pay", "how much have i paid", "balance due", "how much do i owe", "outstanding amount", "amount due", "remaining amount", "payment balance"),
    AVAILABILITY("Are tables available for reservation?", "available tables", "table availability", "book a table", "available slots", "reserve a table", "tables available", "table for", "free tables", "any tables", "table slots"),
    RESERVATION("What is the status of my table reservation?", "reservation status", "my reservation", "booking status", "my table booking", "is my booking confirmed", "reservation confirmed", "check reservation", "check booking", "my bookings"),
    PREORDER("How can I pre-book food for dine-in?", "pre book food", "preorder food", "pre order food", "dine in preorder", "food pre booking", "pre book", "preorder", "pre order", "advance food booking"),
    MENU("What dishes are available, and what are their prices?", "menu", "dish price", "food available", "dishes available", "food price", "biryani price", "what is the price", "price of", "how much is", "cost of", "dish availability", "available dishes"),
    ADVANCE("Why do I need to pay a 50% advance?", "50 advance", "advance payment policy", "why advance", "why do i need to pay", "advance required", "50 percent advance", "half advance", "50 percent payment", "50 payment"),
    CANCELLATION("Can I cancel my order or reservation?", "cancel my order", "cancel order", "cancel my reservation", "cancel reservation", "cancellation policy", "can i cancel", "cancel booking", "cancellation"),
    REFUND("What is the status of my refund?", "refund", "money back", "refund status"),
    CONTACT("How can I contact the restaurant, and what are its opening hours?", "contact", "opening hours", "closing time", "restaurant phone", "restaurant email", "restaurant address", "support number", "what time do you open", "restaurant timings", "phone number", "opening time", "working hours", "when do you close", "restaurant location");

    private final String question;
    private final String[] aliases;
    SupportChatTopic(String question, String... aliases) { this.question = question; this.aliases = aliases; }
    public String question() { return question; }
    static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }
    static boolean greeting(String message) {
        return normalize(message).matches("(hi|hello|hey|namaste|good morning|good afternoon|good evening|hi there|hello there)");
    }
    static Optional<SupportChatTopic> fromKey(String key) {
        return Arrays.stream(values()).filter(t -> t.name().equalsIgnoreCase(key == null ? "" : key.trim())).findFirst();
    }
    static Optional<SupportChatTopic> localMatch(String message) {
        String n = normalize(message);
        for (SupportChatTopic t : values()) if (!n.isBlank() && normalize(t.question).equals(n)) return Optional.of(t);
        // Longest whole-phrase match avoids a generic keyword overriding a specific question.
        SupportChatTopic best = null; int score = 0; boolean tie = false;
        for (SupportChatTopic t : values()) for (String alias : t.aliases) {
            String a = normalize(alias);
            if ((" " + n + " ").contains(" " + a + " ")) {
                if (a.length() > score) { best = t; score = a.length(); tie = false; }
                else if (a.length() == score && best != t) tie = true;
            }
        }
        return tie ? Optional.empty() : Optional.ofNullable(best);
    }
}
