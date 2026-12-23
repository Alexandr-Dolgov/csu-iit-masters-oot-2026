package ru.csu.iit.master2026.oot.hw02orderflow.app;

/** Порт: сценарий сообщает, что случилось. Кто и как отреагирует — решают подписчики. */
public interface OrderEvents {

    void publish(OrderEvent event);
}
