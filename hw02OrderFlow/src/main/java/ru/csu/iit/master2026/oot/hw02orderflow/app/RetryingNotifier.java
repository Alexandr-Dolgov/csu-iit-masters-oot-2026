package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

// декоратор
public class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException( "maxAttempts должен быть меньше 1" );
        }

        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    private void executeWithRetry(Runnable action) {
        for (int attempt = 1; attempt <= maxAttempts; attempt ++) {
            try {
                action.run();
                return;
            }
            catch (NotificationFailedException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }
            }
        }
    }

    @Override
    public void orderPlaced(Order order) {
        executeWithRetry(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        executeWithRetry(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        executeWithRetry(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        executeWithRetry(() -> inner.orderCancelled(order, refund));
    }
}
