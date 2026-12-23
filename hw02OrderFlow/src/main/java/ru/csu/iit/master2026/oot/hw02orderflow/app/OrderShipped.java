package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

public record OrderShipped(Order order) implements OrderEvent {

    public OrderShipped {
        Objects.requireNonNull(order);
    }
}
