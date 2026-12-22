package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Проверка: сумма заказа не больше лимита. Ровно лимит — можно. */
public class MaxTotalCheck implements OrderCheck {

    private final Money max;

    public MaxTotalCheck(Money max) {
        this.max = max;
    }

    @Override
    public void check(Order order, OrderCheckChain chain) {
        if (order.total().compareTo(max) > 0) {
            throw new IllegalArgumentException(
                    "Сумма " + order.total() + " больше лимита " + max);
        }
        chain.proceed(order);
    }
}
