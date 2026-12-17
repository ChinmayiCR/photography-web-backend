package com.photographyweb.web.User;

public class TokenBucket {
    private final double capacity;
    private final double refillRatePerSecond;
    private double tokens;
    private long lastRefillNanos;

    public TokenBucket(double capacity, double refillRatePerSecond) {
        if (capacity <= 0 || refillRatePerSecond <= 0) {
            throw new IllegalArgumentException("Capacity and refill rate must be positive");
        }
        this.capacity = capacity;
        this.tokens = capacity; // start full
        this.refillRatePerSecond = refillRatePerSecond;
        this.lastRefillNanos = System.nanoTime();
    }

    private void refill() {
        long now = System.nanoTime();
        double elapsedSeconds = (now - this.lastRefillNanos) / 1_000_000_000.0;
        if (elapsedSeconds > 0) {
            this.tokens = Math.min(
                this.capacity,
                this.tokens + elapsedSeconds * this.refillRatePerSecond
            );
            this.lastRefillNanos = now;
        }
    }

    public synchronized boolean allowRequest() {
        refill();
        if (this.tokens >= 1.0) {
            this.tokens -= 1.0;
            return true;
        }
        return false; // no tokens left - reject
    }
}