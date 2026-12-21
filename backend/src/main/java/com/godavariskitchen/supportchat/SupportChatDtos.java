package com.godavariskitchen.supportchat;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class SupportChatDtos {
    private SupportChatDtos() {}
    public record Question(String key, String label) {}
    public record Ask(
        @Size(max=500) String message,
        @Size(max=32) String questionKey,
        @Size(max=80) String orderReference,
        @Positive Long reservationId,
        LocalDate date,
        @Min(1) @Max(50) Integer guests,
        @Size(max=100) String menuSearch,
        Boolean allowAi
    ) {
        public Ask(String message, String questionKey, String orderReference, Long reservationId,
                   LocalDate date, Integer guests, String menuSearch) {
            this(message,questionKey,orderReference,reservationId,date,guests,menuSearch,false);
        }
    }
    public record Feedback(@NotNull UUID answerId, @NotNull Boolean satisfied) {}
    public record Reply(String type, String answer, String topic, String source,
                        List<Question> questions, UUID answerId, boolean askFeedback,
                        List<String> requiredFields) {}
}
