package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;

/**
 * Подписчик: по событию OrderCancelled вызывает notifier.orderCancelled.
 * @Order(2) — чтобы бухгалтерия (@Order(1)) напечатала «Возврат …» раньше «отменён».
 */
public final class OrderCancelledSubscriber {

    private final Notifier notifier;

    public OrderCancelledSubscriber(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    @Order(2)
    public void onOrderCancelled(OrderCancelled event) {
        notifier.orderCancelled(event.order(), event.refund());
    }
}