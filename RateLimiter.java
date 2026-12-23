package com.gatepass.security;

import com.gatepass.exception.ApiException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/** Small in-memory sliding-window limiter (per key). Protects login and the paid AI endpoint. */
@Component
public class RateLimiter {

    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    public void check(String key, int maxRequests, Duration window) {
        long now = clock.millis();
        long cutoff = now - window.toMillis();
        Deque<Long> queue = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst() < cutoff) {
                queue.pollFirst();
            }
            if (queue.size() >= maxRequests) {
                throw ApiException.tooManyRequests("Too many requests. Please wait a moment and try again.");
            }
            queue.addLast(now);
        }
        if (hits.size() > 5000) { // keep memory bounded
            hits.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    return e.getValue().isEmpty() || e.getValue().peekLast() < cutoff;
                }
            });
        }
    }
}
