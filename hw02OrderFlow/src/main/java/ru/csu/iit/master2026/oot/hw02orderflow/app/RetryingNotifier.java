package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

/** Декоратор: повторяет любое уведомление, если inner бросил NotificationFailedException. */
public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts >= 1: " + maxAttempts);
        }
        this.inner = Objects.requireNonNull(inner);
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void orderPlaced(Order order) {
        retry(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        retry(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        retry(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        retry(() -> inner.orderCancelled(order, refund));
    }

    private void retry(Runnable call) {
        NotificationFailedException last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                call.run();
                return;
            } catch (NotificationFailedException e) {
                last = e;
            }
        }
        throw last;
    }
}