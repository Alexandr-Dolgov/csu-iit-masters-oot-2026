package ru.csu.iit.master2026.oot.hw01orderflow.domain;

public interface DeliveryTariff {

    Money cost(Money goods);

    int days();

    default boolean isExpress() {
        return false;
    }

    default String deliveryMessage() {
        return "";
    }
}
