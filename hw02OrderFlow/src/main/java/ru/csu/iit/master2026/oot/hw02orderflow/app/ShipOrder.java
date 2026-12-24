package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Сценарий «передать заказ в доставку». Публикует событие OrderShipped. */
public final class ShipOrder {

    private final OrderRepository orders;
    private final OrderEvents events;

    public ShipOrder(OrderRepository orders, OrderEvents events) {
        this.orders = orders;
        this.events = events;
    }

    public void ship(OrderId id) {
        Order order = orders.find(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден " + id));
        order.ship();
        orders.save(order);
        events.publish(new OrderShipped(order));
    }
}