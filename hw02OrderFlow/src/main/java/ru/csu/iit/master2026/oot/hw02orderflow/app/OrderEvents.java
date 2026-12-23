package ru.csu.iit.master2026.oot.hw02orderflow.app;

/**
 * Порт: сценарий сообщает, что случилось. Кто и как отреагирует, решают подписчики —
 * сценарий не знает ни их списка, ни того, кто доставляет события.
 */
public interface OrderEvents {

    void publish(OrderEvent event);
}
