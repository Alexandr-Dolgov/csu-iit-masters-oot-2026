package ru.csu.iit.master2026.oot.hw02orderflow.app;

@FunctionalInterface
public interface OrderEvents {

    void publish(OrderEvent event);
}
