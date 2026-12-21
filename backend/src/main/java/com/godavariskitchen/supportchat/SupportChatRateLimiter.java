package com.godavariskitchen.supportchat;

import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Bounded, per-account, per-process protection. Use shared gateway limits on multi-instance deployment. */
@Component
public class SupportChatRateLimiter {
    private static final int MAX_ACCOUNTS=4096;
    private static final int MAX_REQUESTS=30;
    private static final long WINDOW_MS=60_000;
    private record Window(long started, int count) {}
    private final Map<Long,Window> windows=new HashMap<>();

    public synchronized void check(Long customerId) {
        long now=System.currentTimeMillis();
        windows.entrySet().removeIf(e -> now-e.getValue().started()>=WINDOW_MS);
        Window previous=windows.get(customerId);
        if (previous==null) {
            if(windows.size()>=MAX_ACCOUNTS) reject();
            windows.put(customerId,new Window(now,1));
        } else {
            if(previous.count()>=MAX_REQUESTS) reject();
            windows.put(customerId,new Window(previous.started(),previous.count()+1));
        }
    }

    private static void reject() {
        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Too many support requests. Please wait one minute.");
    }
}
