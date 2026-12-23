package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

import java.util.Objects;

public class OrderPaidNotificationListener {

    private final Notifier notifier;

    public OrderPaidNotificationListener(Notifier notifier) {
        this.notifier = Objects.requireNonNull(notifier);
    }

    @EventListener
    public void onOrderPaid(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
