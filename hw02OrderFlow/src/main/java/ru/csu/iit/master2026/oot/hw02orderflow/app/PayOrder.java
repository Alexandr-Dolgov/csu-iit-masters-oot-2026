package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Сценарий «оплатить заказ». Публикует событие OrderPaid вместо прямого вызова нотификатора. */
public final class PayOrder {

    private final OrderRepository orders;
    private final OrderEvents events;

    public PayOrder(OrderRepository orders, OrderEvents events) {
        this.orders = orders;
        this.events = events;
    }

    public void pay(OrderId id, Money amount) {
        Order order = orders.find(id).orElseThrow(() -> new IllegalArgumentException("Заказ не найден: " + id));
        if (order.total().compareTo(amount) != 0) {
            throw new IllegalArgumentException("Сумма оплаты " + amount + " не совпадает с суммой заказа " + order.total());
        }
        order.pay();
        orders.save(order);
        events.publish(new OrderPaid(order));
    }
}