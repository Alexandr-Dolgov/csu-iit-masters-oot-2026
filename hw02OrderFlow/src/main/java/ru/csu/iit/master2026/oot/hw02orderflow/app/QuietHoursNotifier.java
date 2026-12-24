package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Декоратор «тихие часы»: с 22:00 до 09:00 уведомления копятся в очереди.
 * orderCancelled передаётся сразу.
 */
public final class QuietHoursNotifier implements Notifier {

    private final Notifier inner;
    private final Clock clock;
    private final List<PendingEvent> queue = new ArrayList<>();

    public QuietHoursNotifier(Notifier inner, Clock clock) {
        this.inner = inner;
        this.clock = clock;
    }

    @Override
    public void orderPlaced(Order order) {
        enqueue(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        enqueue(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        enqueue(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        // orderCancelled передаётся сразу, даже в тихие часы
        flushIfNeeded();
        inner.orderCancelled(order, refund);
    }

    /** Передать накопленное сейчас, в любое время. */
    public void flush() {
        List<PendingEvent> toSend = new ArrayList<>(queue);
        queue.clear();
        for (PendingEvent event : toSend) {
            event.action.run();
        }
    }

    private void enqueue(Runnable action) {
        if (isQuietHours()) {
            queue.add(new PendingEvent(action));
        } else {
            flushIfNeeded();
            action.run();
        }
    }

    private void flushIfNeeded() {
        if (!queue.isEmpty()) {
            flush();
        }
    }

    private boolean isQuietHours() {
        LocalTime now = LocalTime.now(clock);
        return !now.isBefore(LocalTime.of(22, 0)) || now.isBefore(LocalTime.of(9, 0));
    }

    private record PendingEvent(Runnable action) {}
}