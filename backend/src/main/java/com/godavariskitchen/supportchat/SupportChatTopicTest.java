package com.godavariskitchen.supportchat;

import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class SupportChatTopicTest {
    @Test void exactlyTenTopics() { assertEquals(10, SupportChatTopic.values().length); }
    @Test void greetingIsRecognized() {
        assertTrue(SupportChatTopic.greeting("Hello!"));
        assertFalse(SupportChatTopic.greeting("Hello, where is my order?"));
    }
    @Test void allButtonsMatchTheirOwnTopic() {
        for (SupportChatTopic t : SupportChatTopic.values()) {
            assertEquals(Optional.of(t), SupportChatTopic.fromKey(t.name()));
            assertEquals(Optional.of(t), SupportChatTopic.localMatch(t.question()));
        }
    }
    @Test void typedQuestionsMatch() {
        assertEquals(Optional.of(SupportChatTopic.ORDER), SupportChatTopic.localMatch("Please track my order GK-123"));
        assertEquals(Optional.of(SupportChatTopic.PAYMENT), SupportChatTopic.localMatch("What is my remaining balance?"));
        assertEquals(Optional.of(SupportChatTopic.REFUND), SupportChatTopic.localMatch("Show my refund status"));
        assertEquals(Optional.of(SupportChatTopic.ADVANCE), SupportChatTopic.localMatch("Why advance payment?"));
        assertEquals(Optional.of(SupportChatTopic.CANCELLATION), SupportChatTopic.localMatch("Can I cancel my order?"));
        assertEquals(Optional.of(SupportChatTopic.AVAILABILITY), SupportChatTopic.localMatch("Are tables available?"));
    }
    @Test void unknownInputIsNotInvented() {
        assertTrue(SupportChatTopic.localMatch("Who invented the telephone?").isEmpty());
        assertTrue(SupportChatTopic.fromKey("DROP_DATABASE").isEmpty());
    }
}
