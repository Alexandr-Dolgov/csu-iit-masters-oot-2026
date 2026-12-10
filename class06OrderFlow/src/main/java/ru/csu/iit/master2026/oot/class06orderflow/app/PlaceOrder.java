package ru.csu.iit.master2026.oot.class06orderflow.app;

import ru.csu.iit.master2026.oot.class06orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Сценарий «оформить заказ». Зависимости приходят снаружи, через конструктор.
 * Часы — тоже зависимость: «сегодня» решает тот, кто собирает приложение. Это шов для тестов.
 */
public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;
    private final Clock clock;

    public PlaceOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        this.orders = orders;
        this.notifier = notifier;
        this.clock = clock;
    }

    /** Одна сигнатура вместо перегрузок: что указать в заказе, решает черновик. */
    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        if (!order.promo().validOn(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Промокод " + order.promo() + " истёк");
        }
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }
}
