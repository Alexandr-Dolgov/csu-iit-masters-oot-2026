package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

public record OrderPaid(Order order) implements OrderEvent {

    public OrderPaid {
        Objects.requireNonNull(order);
    }
}
