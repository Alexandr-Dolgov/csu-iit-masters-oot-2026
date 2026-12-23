package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/**
 * Паттерн «Декоратор»: тот же {@link Notifier}, но с повтором. Что внутри — SMS, почта или другой
 * декоратор, — не знает: ему хватает контракта порта и {@link NotificationFailedException}.
 */
public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    /** @param maxAttempts сколько всего попыток, включая первую */
    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("Нужна хотя бы одна попытка: " + maxAttempts);
        }
        this.inner = inner;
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

    private void retry(Runnable delivery) {
        for (int attempt = 1; ; attempt++) {
            try {
                delivery.run();
                return;
            } catch (NotificationFailedException e) {
                if (attempt == maxAttempts) {
                    throw e;
                }
            }
        }
    }
}
