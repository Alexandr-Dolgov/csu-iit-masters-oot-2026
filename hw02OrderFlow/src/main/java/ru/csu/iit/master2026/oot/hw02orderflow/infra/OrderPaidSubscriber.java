package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

/** Подписчик: по событию OrderPaid вызывает прежний notifier.orderPaid. */
public final class OrderPaidSubscriber {

    private final Notifier notifier;

    public OrderPaidSubscriber(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void onOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}