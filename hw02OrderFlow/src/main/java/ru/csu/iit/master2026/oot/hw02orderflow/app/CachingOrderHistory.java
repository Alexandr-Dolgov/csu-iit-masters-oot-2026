package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

public final class CachingOrderHistory implements OrderHistory {
    private final OrderHistory inner;
    private final Clock clock;
    private final Duration ttl;
    private List<Order> cached;
    private Instant loadedAt;

    public CachingOrderHistory(OrderHistory inner, Clock clock, Duration ttl) {
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Срок хранения должен быть положительным");
        }
        this.inner = inner;
        this.clock = clock;
        this.ttl = ttl;
    }

    @Override
    public synchronized List<Order> findAll() {
        Instant now = clock.instant();
        if (cached == null || Duration.between(loadedAt, now).compareTo(ttl) >= 0) {
            cached = List.copyOf(inner.findAll());
            loadedAt = now;
        }
        return cached;
    }

    public synchronized void invalidate() {
        cached = null;
        loadedAt = null;
    }
}
