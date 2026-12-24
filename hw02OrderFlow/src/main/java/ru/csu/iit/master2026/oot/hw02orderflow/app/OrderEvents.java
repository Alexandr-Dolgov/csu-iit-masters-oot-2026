package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт публикации событий заказа. Сценарии знают только о нём, а не о конкретном брокере. */
@FunctionalInterface
public interface OrderEvents {

    void publish(OrderEvent event);
}
