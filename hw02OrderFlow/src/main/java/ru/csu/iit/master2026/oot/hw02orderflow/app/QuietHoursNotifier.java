package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalTime;
import java.util.ArrayDeque;
import java.util.Deque;

public class QuietHoursNotifier implements Notifier {

    private final Notifier inner;
    private final Clock clock;

    private final Deque<Runnable> pending = new ArrayDeque<>();

    public QuietHoursNotifier(Notifier inner, Clock clock) {
        this.inner = inner;
        this.clock = clock;
    }

    @Override
    public void orderPlaced(Order order) {
        sendOrQueue(() -> inner.orderPlaced(order), false);
    }

    @Override
    public void orderPaid(Order order) {
        sendOrQueue(() -> inner.orderPaid(order), false);
    }

    @Override
    public void orderShipped(Order order) {
        sendOrQueue(() -> inner.orderShipped(order), false);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        sendOrQueue(() -> inner.orderCancelled(order, refund), true
        );
    }

    private boolean isQuietHours() {
        LocalTime time = LocalTime.now(clock);

        return !time.isBefore(LocalTime.of(22, 0)) || time.isBefore(LocalTime.of(9, 0));
    }

    private synchronized void sendOrQueue(Runnable action, boolean urgent) {

        if (isQuietHours()) {
            if (urgent) {
                action.run();
            } else {
                pending.addLast(action);
            }
            return;
        }

        flush();
        action.run();
    }

    public synchronized void flush() {
        while (!pending.isEmpty()) {
            pending.getFirst().run();
            pending.removeFirst();
        }
    }
}