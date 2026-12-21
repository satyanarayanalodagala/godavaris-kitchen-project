package com.godavariskitchen.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AiChatRequest {

    @NotBlank(message = "Message is required")
    @Size(
        max = 2000,
        message = "Message must not exceed 2000 characters"
    )
    private String message;

    /**
     * Optional recent conversation turns (memory).
     * The frontend sends the last few exchanges so follow-up
     * questions like "and its price?" make sense to the AI.
     * Each turn: { "role": "user" | "assistant", "content": "..." }
     */
    private List<ChatTurn> history;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChatTurn {
        private String role;
        private String content;
    }
}
