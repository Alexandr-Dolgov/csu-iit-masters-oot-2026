package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;

import java.util.Objects;

/** Подписчик на отмену заказа: уведомляет клиента после бухгалтерии. */
public final class OrderCancelledNotificationListener {

    private final Notifier notifier;

    public OrderCancelledNotificationListener(Notifier notifier) {
        this.notifier = Objects.requireNonNull(notifier, "notifier must not be null");
    }

    @EventListener
    @Order(2)
    public void onOrderCancelled(OrderCancelled event) {
        notifier.orderCancelled(event.order(), event.refund());
    }
}
