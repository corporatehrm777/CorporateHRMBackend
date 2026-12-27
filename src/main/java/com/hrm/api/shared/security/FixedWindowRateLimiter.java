package com.hrm.api.shared.security;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded, in-memory fixed-window counter shared by the anonymous and per-user request limiters.
 * State is capped at {@code maxTrackedKeys}; when full, unknown keys are rejected rather than letting an
 * attacker grow memory without bound. Multi-node deployments add an ingress/WAF limit on top.
 */
public final class FixedWindowRateLimiter {

    private static final long CLEANUP_INTERVAL = 256;

    private final Clock clock;
    private final long windowSeconds;
    private final int maxTrackedKeys;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicLong requests = new AtomicLong();

    public FixedWindowRateLimiter(Clock clock, Duration window, int maxTrackedKeys) {
        this.clock = clock;
        this.windowSeconds = Math.max(1, window.toSeconds());
        this.maxTrackedKeys = maxTrackedKeys;
    }

    public long windowSeconds() {
        return windowSeconds;
    }

    /** Counts one request for {@code key}; false once the key exceeded {@code maxRequests} in the current window. */
    public boolean tryAcquire(String key, int maxRequests) {
        long window = clock.instant().getEpochSecond() / windowSeconds;
        if (requests.incrementAndGet() % CLEANUP_INTERVAL == 0) {
            counters.entrySet().removeIf(entry -> entry.getValue().window() < window - 1);
        }
        if (!counters.containsKey(key) && counters.size() >= maxTrackedKeys) {
            return false;
        }
        WindowCounter counter = counters.compute(key, (ignored, current) ->
            current == null || current.window() != window
                ? new WindowCounter(window, 1)
                : new WindowCounter(window, current.count() + 1));
        return counter.count() <= maxRequests;
    }

    private record WindowCounter(long window, int count) {}
}
