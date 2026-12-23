package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Set;

public record TrustedCustomerCheck(Set<CustomerId> trusted) implements OrderCheck {

    public TrustedCustomerCheck {
        trusted = Set.copyOf(trusted);
    }

    @Override
    public void check(Order order, OrderCheckChain chain) {
        if (!trusted.contains(order.customer().id())) {
            chain.proceed(order);
        }
    }
}
