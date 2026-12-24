package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

/** Подписчик: по событию оплаты вызывает прежнее уведомление клиента. */
public final class OrderPaidNotifier {

    private final Notifier notifier;

    public OrderPaidNotifier(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void on(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
