package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

/** Цепочка проверок: передать заказ следующему звену. */
public interface OrderCheckChain {

    void proceed(Order order);
}
