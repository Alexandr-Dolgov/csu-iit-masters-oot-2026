package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

/**
 * Паттерн «Декоратор»: повторяет вызов любого {@link Notifier} при {@link NotificationFailedException}.
 * Остальные исключения пробрасываются сразу, без повтора.
 */
public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        this.inner = Objects.requireNonNull(inner, "inner must not be null");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts >= 1: " + maxAttempts);
        }
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void orderPlaced(Order order) {
        attempt(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        attempt(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        attempt(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        attempt(() -> inner.orderCancelled(order, refund));
    }

    private void attempt(Runnable action) {
        NotificationFailedException last = null;
        for (int i = 1; i <= maxAttempts; i++) {
            try {
                action.run();
                return;
            } catch (NotificationFailedException e) {
                last = e;
            }
        }
        throw last;
    }
}
