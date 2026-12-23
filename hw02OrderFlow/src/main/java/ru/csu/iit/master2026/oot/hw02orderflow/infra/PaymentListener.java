package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;

public final class PaymentListener {

    private final Notifier notifier;

    public PaymentListener(Notifier notifier) {
        this.notifier = notifier;
    }

    @EventListener
    public void onPayment(OrderPaid event) {
        notifier.orderPaid(event.order());
    }
}
