package ru.csu.iit.master2026.oot.class06orderflow.app;

import ru.csu.iit.master2026.oot.class06orderflow.domain.Order;

import java.time.LocalDate;

/** Сценарий «оформить заказ». Зависимости приходят снаружи, через конструктор. */
public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;

    public PlaceOrder(OrderRepository orders, Notifier notifier) {
        this.orders = orders;
        this.notifier = notifier;
    }

    /** Одна сигнатура вместо перегрузок: что указать в заказе, решает черновик. */
    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        if (!order.promo().validOn(LocalDate.now())) {
            throw new IllegalArgumentException("Промокод " + order.promo() + " истёк");
        }
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }
}
