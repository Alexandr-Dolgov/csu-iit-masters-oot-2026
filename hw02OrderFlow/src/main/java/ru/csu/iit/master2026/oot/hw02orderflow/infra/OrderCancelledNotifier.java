package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;

/** Подписчик: по событию отмены уведомляет клиента. */
public final class OrderCancelledNotifier {

    private final Notifier notifier;

    public OrderCancelledNotifier(Notifier notifier) {
        this.notifier = notifier;
    }

    @Order(2)
    @EventListener
    public void on(OrderCancelled event) {
        notifier.orderCancelled(event.order(), event.refund());
    }
}
