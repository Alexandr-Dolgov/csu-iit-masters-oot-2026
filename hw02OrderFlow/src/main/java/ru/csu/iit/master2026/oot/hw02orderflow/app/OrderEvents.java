package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт публикации событий заказа. Сценарии не знают, кто и как на них реагирует. */
public interface OrderEvents {

    void publish(OrderEvent event);
}
