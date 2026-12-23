package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.util.List;

public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;
    private final OrderCheckChain chain;

    public PlaceOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        this(orders, notifier, List.of(new PromoValidCheck(clock)));
    }

    public PlaceOrder(OrderRepository orders, Notifier notifier, List<OrderCheck> checks) {
        this.orders = orders;
        this.notifier = notifier;
        this.chain = OrderCheckChain.of(checks);
    }

    /** Одна сигнатура вместо перегрузок: что указать в заказе, решает черновик. */
    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        chain.proceed(order);
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }
}
