package com.hmm.landing.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 같은 IP 해시에서 시간당 제출 횟수를 제한한다.
 * 인스턴스 하나짜리 실험 서버라 메모리로 충분하다.
 */
@Component
public class SubmitRateLimiter {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final Map<String, Deque<Instant>> hits = new ConcurrentHashMap<>();
    private final int maxPerHour;

    public SubmitRateLimiter(@Value("${app.rate-limit.max-submits-per-hour}") int maxPerHour) {
        this.maxPerHour = maxPerHour;
    }

    public boolean allow(String key) {
        Instant cutoff = Instant.now().minus(WINDOW);
        Deque<Instant> window = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
                window.pollFirst();
            }
            if (window.size() >= maxPerHour) {
                return false;
            }
            window.addLast(Instant.now());
            return true;
        }
    }

    /** 오래된 키가 쌓이지 않게 한 시간마다 비운다. */
    public void prune() {
        Instant cutoff = Instant.now().minus(WINDOW);
        hits.entrySet().removeIf(entry -> {
            Deque<Instant> window = entry.getValue();
            synchronized (window) {
                while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
                    window.pollFirst();
                }
                return window.isEmpty();
            }
        });
    }
}
