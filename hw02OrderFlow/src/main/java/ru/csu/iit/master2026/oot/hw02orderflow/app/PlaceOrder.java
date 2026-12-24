package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * Сценарий «оформить заказ». Зависимости приходят снаружи, через конструктор.
 * Часы — тоже зависимость: «сегодня» решает тот, кто собирает приложение. Это шов для тестов.
 */
public final class PlaceOrder {

    private final OrderRepository orders;
    private final Notifier notifier;
    private final List<OrderCheck> checks;

    public PlaceOrder(OrderRepository orders, Notifier notifier, Clock clock) {
        this(orders, notifier, List.of(new PromoValidCheck(clock)));
    }

    public PlaceOrder(OrderRepository orders, Notifier notifier, List<OrderCheck> checks) {
        this.orders = Objects.requireNonNull(orders);
        this.notifier = Objects.requireNonNull(notifier);
        this.checks = List.copyOf(checks);
    }

    /** Одна сигнатура вместо перегрузок: что указать в заказе, решает черновик. */
    public Order place(Order.Builder draft) {
        Order order = draft.build(orders.nextId());
        new Chain(checks).proceed(order);
        orders.save(order);
        notifier.orderPlaced(order);
        return order;
    }
    private static final class Chain implements OrderCheckChain {

        private final List<OrderCheck> checks;
        private int index = 0;

        Chain(List<OrderCheck> checks) {
            this.checks = checks;
        }

        @Override
        public void proceed(Order order) {
            if (index < checks.size()) {
                OrderCheck check = checks.get(index++);
                check.check(order, this);
            }
        }
    }
}
