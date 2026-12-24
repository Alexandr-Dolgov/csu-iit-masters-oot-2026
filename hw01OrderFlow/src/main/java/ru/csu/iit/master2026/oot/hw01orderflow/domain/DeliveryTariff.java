package ru.csu.iit.master2026.oot.hw01orderflow.domain;

public interface DeliveryTariff {
    Money cost(Money goods);
    int days();

    /** Возвращает текст обещания доставки для уведомления (или пустую строку, если обещания нет). */
    default String notificationPromise() {
        return "";
    }

    /** Является ли этот тариф экспресс-доставкой (используется в отчётах). */
    default boolean isExpress() {
        return false;
    }
}