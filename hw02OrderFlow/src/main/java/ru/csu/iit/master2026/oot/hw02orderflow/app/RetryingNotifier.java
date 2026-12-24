package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.function.Consumer;

/** Декоратор повтора: если inner бросил NotificationFailedException — повторяем. */
public final class RetryingNotifier implements Notifier {

    private final Notifier inner;
    private final int maxAttempts;

    public RetryingNotifier(Notifier inner, int maxAttempts) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts >= 1: " + maxAttempts);
        }
        this.inner = inner;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public void orderPlaced(Order order) {
        retry(n -> n.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        retry(n -> n.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        retry(n -> n.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        retry(n -> n.orderCancelled(order, refund));
    }

    private void retry(Consumer<Notifier> action) {
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                action.accept(inner);
                return; // Успех — выходим
            } catch (NotificationFailedException e) {
                if (attempt == maxAttempts) {
                    throw e; // Последняя попытка — пробрасываем
                }
                // Иначе — повторяем
            }
        }
    }
}