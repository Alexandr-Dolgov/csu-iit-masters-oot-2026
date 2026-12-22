package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

public class OrderPaidNotifierListener {
    private final Notifier notifier;

    public OrderPaidNotifierListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void onOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
