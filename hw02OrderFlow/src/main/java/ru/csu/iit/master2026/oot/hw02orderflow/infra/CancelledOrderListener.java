package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;

public class CancelledOrderListener {

    private final Notifier notifier;

    public CancelledOrderListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    @Order(1)
    public void onCancelled(OrderCancelled event) {
        notifier.orderCancelled(
                event.order(),
                event.refund()
        );
    }
}