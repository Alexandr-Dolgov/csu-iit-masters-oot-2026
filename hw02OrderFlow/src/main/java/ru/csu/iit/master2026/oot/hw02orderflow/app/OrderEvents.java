package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт публикации событий заказов. */
public interface OrderEvents {

    void publish(OrderEvent event);
}
