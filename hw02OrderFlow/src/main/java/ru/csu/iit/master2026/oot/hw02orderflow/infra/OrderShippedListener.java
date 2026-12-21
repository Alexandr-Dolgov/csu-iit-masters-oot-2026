package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;

public final class OrderShippedListener {

    private final Notifier notifier;

    public OrderShippedListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        notifier.orderShipped(event.order());
    }
}
