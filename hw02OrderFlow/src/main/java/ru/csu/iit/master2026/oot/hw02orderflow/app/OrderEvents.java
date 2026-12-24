package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт публикации событий заказа. Кто доставит событие подписчикам, решает сборка. */
@FunctionalInterface
public interface OrderEvents {

    void publish(OrderEvent event);
}
