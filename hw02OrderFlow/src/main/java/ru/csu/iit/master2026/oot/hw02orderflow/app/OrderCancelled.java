package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Событие: заказ отменён. refund — сколько вернуть клиенту, ZERO если заказ не был оплачен. */
public record OrderCancelled(Order order, Money refund) implements OrderEvent {
}