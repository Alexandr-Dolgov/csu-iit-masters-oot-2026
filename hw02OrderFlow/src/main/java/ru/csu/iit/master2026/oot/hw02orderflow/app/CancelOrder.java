package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Сценарий «отменить заказ»: оплаченный заказ возвращает деньги. Публикует OrderCancelled. */
public final class CancelOrder {

    private final OrderRepository orders;
    private final OrderEvents events;

    public CancelOrder(OrderRepository orders, OrderEvents events) {
        this.orders = orders;
        this.events = events;
    }

    public void cancel(OrderId id) {
        Order order = orders.find(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден " + id));
        Money refund = order.status().paid() ? order.total() : Money.ZERO;
        order.cancel();
        orders.save(order);
        events.publish(new OrderCancelled(order, refund));
    }
}