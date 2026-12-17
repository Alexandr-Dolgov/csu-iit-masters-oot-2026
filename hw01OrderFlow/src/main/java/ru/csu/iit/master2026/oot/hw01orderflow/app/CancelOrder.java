package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;

/** Сценарий «отменить заказ»: оплаченный заказ возвращает деньги. */
public final class CancelOrder {

    private final OrderRepository orders;
    private final Notifier notifier;

    public CancelOrder(OrderRepository orders, Notifier notifier) {
        this.orders = orders;
        this.notifier = notifier;
    }

    public void cancel(OrderId id) {
        Order order = orders.find(id)
                .orElseThrow(() -> new IllegalArgumentException("Заказ не найден " + id));
        Money refund = calculateRefund(order);
        order.cancel();
        orders.save(order);
        notifier.orderCancelled(order, refund);
    }

    private Money calculateRefund(Order order) {
        if (order.status().equals(OrderStatus.ASSEMBLING)) {
            return order.total().percent(95);
        }

        return order.status().paid() ? order.total() : Money.ZERO;
    }
}
