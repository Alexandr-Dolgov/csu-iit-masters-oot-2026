package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Фразы четырёх событий заказа и приписка об экспресс-доставке. */
public interface Phrases {

    String orderPlaced(String customerName, OrderId id, String amount);

    String expressSuffix();

    String orderPaid(OrderId id);

    String orderShipped(OrderId id, int days);

    String orderCancelled(OrderId id);
}
