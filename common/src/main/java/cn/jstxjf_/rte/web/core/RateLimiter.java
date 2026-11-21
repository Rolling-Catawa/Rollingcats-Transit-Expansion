package cn.jstxjf_.rte.web.core;

import java.util.HashMap;
import java.util.Map;

public final class RateLimiter {

    private static final int MAX_KEYS = 4096;

    private final double capacity;
    private final double refillPerMillisecond;
    private final Map<String, Bucket> buckets = new HashMap<>();

    public RateLimiter(int capacity, long refillWindowMillis) {
        this.capacity = capacity;
        this.refillPerMillisecond = capacity / (double) refillWindowMillis;
    }

    public synchronized boolean tryAcquire(String key, long now) {
        Bucket bucket = buckets.get(key);
        if (bucket == null) {
            if (buckets.size() >= MAX_KEYS) {
                buckets.values().removeIf(existing -> existing.level(now, capacity, refillPerMillisecond) >= capacity);
                if (buckets.size() >= MAX_KEYS) {
                    return false;
                }
            }
            bucket = new Bucket(capacity, now);
            buckets.put(key, bucket);
        }
        final double level = bucket.level(now, capacity, refillPerMillisecond);
        bucket.tokens = level;
        bucket.updatedAt = now;
        if (level < 1) {
            return false;
        }
        bucket.tokens = level - 1;
        return true;
    }

    private static final class Bucket {

        private double tokens;
        private long updatedAt;

        private Bucket(double tokens, long updatedAt) {
            this.tokens = tokens;
            this.updatedAt = updatedAt;
        }

        private double level(long now, double capacity, double refill) {
            return Math.min(capacity, tokens + Math.max(0, now - updatedAt) * refill);
        }
    }
}
