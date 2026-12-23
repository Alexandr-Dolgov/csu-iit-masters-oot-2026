package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;

/** Паттерн «Наблюдатель», подписчик: по событию заказа уведомляет через {@link Notifier}. */
public final class CustomerNotifications {

    private final Notifier notifier;

    public CustomerNotifications(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void on(OrderPaid event) {
        notifier.orderPaid(event.order());
    }

    @EventListener
    public void on(OrderShipped event) {
        notifier.orderShipped(event.order());
    }
}
