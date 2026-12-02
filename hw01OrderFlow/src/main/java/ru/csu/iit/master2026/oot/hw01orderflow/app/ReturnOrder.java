package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;

public final class ReturnOrder {
    private final OrderRepository orders;
    private final Notifier notifier;

    public ReturnOrder(OrderRepository orders, Notifier notifier) {
        this.orders = orders;
        this.notifier = notifier;
    }

    public void returnOrder(OrderId id) {
        Order order = orders.find(id).orElseThrow(() -> new IllegalArgumentException("Заказ не найден: " + id));
        order.returnOrder(); // Бросит IllegalStateException, если статус не SHIPPED
        orders.save(order);
        notifier.orderCancelled(order, order.total()); // Полный возврат
    }
}