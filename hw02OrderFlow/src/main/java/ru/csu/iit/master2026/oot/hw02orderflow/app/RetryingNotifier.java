package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        this.inner = Objects.requireNonNull(inner);
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("Количество попыток должно быть не меньше 1");
        }
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void orderPlaced(Order order) {
        execute(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        execute(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        execute(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        execute(() -> inner.orderCancelled(order, refund));
    }

    private void execute(Runnable action) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                action.run();
                return;
            } catch (NotificationFailedException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }
            }
        }
    }
}
