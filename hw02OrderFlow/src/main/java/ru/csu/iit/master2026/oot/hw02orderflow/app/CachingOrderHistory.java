package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Кэширующий прокси: тот же {@link OrderHistory}, решение — когда звать {@code inner}.
 * Пока не истекло {@code ttl}, {@code findAll()} отвечает запомненным списком.
 */
public final class CachingOrderHistory implements OrderHistory {

    private final OrderHistory inner;
    private final Clock clock;
    private final Duration ttl;
    private List<Order> cached;
    private Instant cachedAt;

    public CachingOrderHistory(OrderHistory inner, Clock clock, Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("ttl должен быть положительным: " + ttl);
        }
        this.inner = inner;
        this.clock = clock;
        this.ttl = ttl;
    }

    @Override
    public List<Order> findAll() {
        Instant now = clock.instant();
        if (cached != null && Duration.between(cachedAt, now).compareTo(ttl) < 0) {
            return cached;
        }
        cached = List.copyOf(inner.findAll());
        cachedAt = now;
        return cached;
    }

    public void invalidate() {
        cached = null;
        cachedAt = null;
    }
}
