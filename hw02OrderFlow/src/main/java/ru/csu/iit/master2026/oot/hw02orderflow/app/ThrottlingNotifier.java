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

public final class ThrottlingNotifier implements Notifier {

    private final Notifier inner;
    private final Clock clock;
    private final int perHour;

    private final Map<CustomerId, Deque<Instant>> history = new HashMap<>();

    private int dropped;

    public ThrottlingNotifier(Notifier inner, Clock clock, int perHour) {
        if (perHour < 1) {
            throw new IllegalArgumentException(
                    "Количество уведомлений в час должно быть не меньше 1"
            );
        }

        this.inner = inner;
        this.clock = clock;
        this.perHour = perHour;
    }

    @Override
    public void orderPlaced(Order order) {
        send(order, false, () -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        send(order, false, () -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        send(order, false, () -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        send(order, true, () -> inner.orderCancelled(order, refund));
    }

    public int dropped() {
        return dropped;
    }


    private Deque<Instant> recentNotifications(CustomerId customerId, Instant now) {
        Deque<Instant> timestamps = history.computeIfAbsent(
                customerId, id -> new ArrayDeque<>()
        );

        Instant cutoff = now.minus(Duration.ofHours(1));

        while (!timestamps.isEmpty() && !timestamps.peekFirst().isAfter(cutoff)) {
            timestamps.removeFirst();
        }

        return timestamps;
    }

    private void send(Order order, boolean alwaysSend, Runnable action) {
        Instant now = clock.instant();
        CustomerId customerId = order.customer().id();

        Deque<Instant> timestamps = recentNotifications(customerId, now);

        if (!alwaysSend && timestamps.size() >= perHour) {
            dropped++;
            return;
        }

        action.run();
        timestamps.addLast(now);
    }
}