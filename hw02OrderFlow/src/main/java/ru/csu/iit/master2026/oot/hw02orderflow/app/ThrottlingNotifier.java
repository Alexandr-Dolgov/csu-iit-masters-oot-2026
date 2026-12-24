package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Не больше perHour уведомлений одному клиенту за последний час.
 * Лишние не передаются inner и пропадают. orderCancelled передаётся всегда и тоже учитывается.
 */
public final class ThrottlingNotifier implements Notifier {

    private final Notifier inner;
    private final Clock clock;
    private final int perHour;
    private final Map<CustomerId, Deque<Instant>> sent = new HashMap<>();
    private int dropped = 0;

    public ThrottlingNotifier(Notifier inner, Clock clock, int perHour) {
        if (perHour < 1) {
            throw new IllegalArgumentException("perHour >= 1: " + perHour);
        }
        this.inner = inner;
        this.clock = clock;
        this.perHour = perHour;
    }

    @Override
    public void orderPlaced(Order order) {
        trySend(order, () -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        trySend(order, () -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        trySend(order, () -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        Instant now = clock.instant();
        Instant hourAgo = now.minus(Duration.ofHours(1));
        Deque<Instant> times = sent.computeIfAbsent(order.customer().id(), k -> new ArrayDeque<>());
        while (!times.isEmpty() && !times.peekFirst().isAfter(hourAgo)) {
            times.pollFirst();
        }
        inner.orderCancelled(order, refund);
        times.addLast(now);
    }

    private void trySend(Order order, Runnable action) {
        Instant now = clock.instant();
        Instant hourAgo = now.minus(Duration.ofHours(1));
        Deque<Instant> times = sent.computeIfAbsent(order.customer().id(), k -> new ArrayDeque<>());
        while (!times.isEmpty() && !times.peekFirst().isAfter(hourAgo)) {
            times.pollFirst();
        }
        if (times.size() >= perHour) {
            dropped++;
            return;
        }
        action.run();
        times.addLast(now);
    }

    public int dropped() {
        return dropped;
    }
}