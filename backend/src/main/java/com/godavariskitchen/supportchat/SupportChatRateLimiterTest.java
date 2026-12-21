package com.godavariskitchen.supportchat;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class SupportChatRateLimiterTest {
    @Test void boundsRequestsSeparatelyForEachCustomer() {
        SupportChatRateLimiter limiter=new SupportChatRateLimiter();
        for(int i=0;i<30;i++) limiter.check(7L);
        var ex=assertThrows(ResponseStatusException.class,()->limiter.check(7L));
        assertEquals(429,ex.getStatusCode().value());
        assertDoesNotThrow(()->limiter.check(8L));
    }
}
