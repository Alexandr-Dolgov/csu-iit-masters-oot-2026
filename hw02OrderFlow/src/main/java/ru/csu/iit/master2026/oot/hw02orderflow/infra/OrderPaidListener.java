package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

/** Подписчик: по событию оплаты уведомляет клиента через прежний {@link Notifier}. */
public final class OrderPaidListener {

    private final Notifier notifier;

    public OrderPaidListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void onOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
