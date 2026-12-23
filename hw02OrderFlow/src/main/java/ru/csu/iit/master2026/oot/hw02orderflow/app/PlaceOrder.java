package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.util.List;

/**
 * Сценарий «оформить заказ». Зависимости приходят снаружи, через конструктор.
 */
public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;
    private final List<OrderCheck> checks;

    public PlaceOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        this(orders, notifier, List.of(new PromoValidCheck(clock)));
    }

    public PlaceOrder(OrderRepository orders, Notifier notifier, List<OrderCheck> checks) {
        this.orders = orders;
        this.notifier = notifier;
        this.checks = List.copyOf(checks);
    }

    /** Одна сигнатура вместо перегрузок: что указать в заказе, решает черновик. */
    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        checkOrder(order, 0);
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }

    private void checkOrder(Order order, int position) {
        if (position < checks.size()) {
            OrderCheck check = checks.get(position);
            check.check(order, next -> checkOrder(next, position + 1));
        }
    }
}
