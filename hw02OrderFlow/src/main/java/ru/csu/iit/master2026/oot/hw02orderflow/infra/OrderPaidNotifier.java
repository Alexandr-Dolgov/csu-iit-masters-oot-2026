package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

@Component
public class OrderPaidNotifier {
    private final Notifier notifier;

    public OrderPaidNotifier(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void handleOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
