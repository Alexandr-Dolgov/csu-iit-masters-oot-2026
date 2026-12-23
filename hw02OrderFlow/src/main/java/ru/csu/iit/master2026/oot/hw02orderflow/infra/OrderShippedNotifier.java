package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;

import java.util.Objects;

/** Подписчик на OrderShipped: сохраняет прежнее поведение Notifier.orderShipped. */
public final class OrderShippedNotifier {

    private final Notifier notifier;

    public OrderShippedNotifier(Notifier notifier) {
        this.notifier = Objects.requireNonNull(notifier);
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        notifier.orderShipped(event.order());
    }
}
