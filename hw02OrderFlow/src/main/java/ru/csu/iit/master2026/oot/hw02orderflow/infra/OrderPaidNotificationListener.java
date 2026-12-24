package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

import java.util.Objects;

/** Подписчик на оплату заказа: вызывает прежнее уведомление через {@link Notifier}. */
public final class OrderPaidNotificationListener {

    private final Notifier notifier;

    public OrderPaidNotificationListener(Notifier notifier) {
        this.notifier = Objects.requireNonNull(notifier, "notifier must not be null");
    }

    @EventListener
    public void onOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
