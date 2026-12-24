package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;

/** Подписчик на событие OrderShipped: вызывает notifier.orderShipped. */
@Component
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