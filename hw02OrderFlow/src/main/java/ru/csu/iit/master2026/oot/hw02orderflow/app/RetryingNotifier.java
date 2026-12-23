package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

public class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("Попыток не может быть меньше 1.");
        }

        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    private void submitNotificationWithRetry(Runnable submitNotification) {
        int attempts = 0;
        while (true) {
            attempts++;
            try {
                submitNotification.run();
                return;
            } catch (NotificationFailedException e) {
                if (attempts >= maxAttempts) {
                    throw e;
                }
            }
        }
    }

    @Override
    public void orderPlaced(Order order) {
        submitNotificationWithRetry(() -> inner.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        submitNotificationWithRetry(() -> inner.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        submitNotificationWithRetry(() -> inner.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        submitNotificationWithRetry(() -> inner.orderCancelled(order, refund));
    }
}
