package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class CachingOrderHistory implements OrderHistory {

    private final OrderHistory inner;
    private final Clock clock;
    private final Duration ttl;

    private List<Order> cached;
    private Instant cachedAt;

    public CachingOrderHistory(OrderHistory inner, Clock clock, Duration ttl) {
        this.inner = Objects.requireNonNull(inner);
        this.clock = Objects.requireNonNull(clock);
        this.ttl = Objects.requireNonNull(ttl);
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl должен быть положительным");
        }
    }

    @Override
    public List<Order> findAll() {
        Instant now = clock.instant();
        if (cached == null || cachedAt == null || !now.isBefore(cachedAt.plus(ttl))) {
            cached = List.copyOf(inner.findAll());
            cachedAt = now;
        }

        return cached;
    }

    public void invalidate() {
        cached = null;
        cachedAt = null;
    }
}
