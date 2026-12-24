package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Событие: заказ передан в доставку. */
public record OrderShipped(Order order) implements OrderEvent {
}