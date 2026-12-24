package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Заказ отменён. {@code refund} — сколько вернуть клиенту, {@link Money#ZERO} если оплаты не было. */
public record OrderCancelled(Order order, Money refund) implements OrderEvent {
}
