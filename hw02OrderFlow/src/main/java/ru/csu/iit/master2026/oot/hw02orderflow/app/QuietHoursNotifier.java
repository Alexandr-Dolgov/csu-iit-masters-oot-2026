package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

public class QuietHoursNotifier implements Notifier{

    private final Notifier inner;
    private final Clock clock;

    private final Deque<Runnable> pending = new ArrayDeque<>();

    public QuietHoursNotifier(Notifier inner, Clock clock) {
        this.inner = Objects.requireNonNull(inner);
        this.clock = Objects.requireNonNull(clock);
    }

    private boolean isQuietHours() {
        LocalTime time = LocalTime.now(clock);

        return !time.isBefore(LocalTime.of(22, 0)) || time.isBefore(LocalTime.of(9, 0));
    }

    private synchronized void sendOrQueue(Runnable notification) {
        if (isQuietHours()) {
            pending.addLast(notification);
        }
        else {
            flush();
            notification.run();
        }
    }

    public synchronized void flush() {
        while (!pending.isEmpty()) {
            Runnable notification = pending.peekFirst();
            notification.run();
            pending.removeFirst();
        }
    }

    @Override
    public void orderPlaced(Order order) {
        sendOrQueue(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        sendOrQueue(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        sendOrQueue(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        inner.orderCancelled(order, refund);
    }
}
