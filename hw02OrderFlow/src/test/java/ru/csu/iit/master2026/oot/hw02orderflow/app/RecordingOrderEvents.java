package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import java.util.ArrayList;
import java.util.List;

class RecordingOrderEvents implements OrderEvents {
    final List<String> events = new ArrayList<>();

    @Override
    public void publish(OrderEvent event) {
        if (event instanceof OrderPaid orderPaid) {
            events.add("paid " + orderPaid.order().id());
        }
    }
}
