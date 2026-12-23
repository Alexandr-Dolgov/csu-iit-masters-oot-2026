package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.List;

public interface OrderCheckChain {
    void proceed(Order order);

    static OrderCheckChain of(List<OrderCheck> checks) {
        OrderCheckChain chain = order -> {};
        for (OrderCheck check : checks.reversed()) {
            OrderCheckChain next = chain;
            chain = order -> check.check(order, next);
        }
        return chain;
    }
}
