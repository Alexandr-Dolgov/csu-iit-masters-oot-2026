package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.util.List;

/**
 * Сценарий «оформить заказ». Зависимости приходят снаружи, через конструктор.
 * Проверки — цепочка обязанностей: каждая решает, отклонить, передать дальше или пропустить.
 */
public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;
    private final List<OrderCheck> checks;

    public PlaceOrder(OrderRepository orders, Notifier notifier, List<OrderCheck> checks) {
        this.orders = orders;
        this.notifier = notifier;
        this.checks = List.copyOf(checks);
    }

    /** Прежний конструктор: цепочка из одной проверки промокода. */
    public PlaceOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        this(orders, notifier, List.of(new PromoValidCheck(clock)));
    }

    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        runChecks(order, 0);
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }

    private void runChecks(Order order, int index) {
        if (index >= checks.size()) {
            return; // цепочка пройдена
        }
        OrderCheckChain chain = next -> runChecks(next, index + 1);
        checks.get(index).check(order, chain);
    }
}

