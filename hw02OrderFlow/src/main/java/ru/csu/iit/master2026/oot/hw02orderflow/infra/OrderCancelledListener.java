package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;

/** Подписчик: по событию отмены уведомляет клиента через прежний {@link Notifier}. */
public final class OrderCancelledListener {

    private final Notifier notifier;

    public OrderCancelledListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    @Order(1)
    public void onOrderCancelled(OrderCancelled event) {
        notifier.orderCancelled(event.order(), event.refund());
    }
}
