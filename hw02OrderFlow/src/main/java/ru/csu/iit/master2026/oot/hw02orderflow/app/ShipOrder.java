package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.util.Objects;

/** Сценарий «передать заказ в доставку». */
public final class ShipOrder {

    private final OrderRepository orders;
    private final OrderEvents events;

    public ShipOrder(OrderRepository orders, OrderEvents events) {
        this.orders = Objects.requireNonNull(orders);
        this.events = Objects.requireNonNull(events);
    }

    public void ship(OrderId id) {
        Order order = orders.find(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден " + id));
        order.ship();
        orders.save(order);
        events.publish(new OrderShipped(order));
    }
}
