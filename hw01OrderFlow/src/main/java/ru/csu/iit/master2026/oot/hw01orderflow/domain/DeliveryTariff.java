package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import java.util.Optional;

/**
 * Тариф доставки: сколько стоит, сколько дней везти и что обещать клиенту.
 *
 * <p>Паттерн «Стратегия»: {@link Order} — контекст, тариф — сменяемый алгоритм.
 * Новый тариф — новый класс; код, который считает доставку, при этом не меняется.
 */
public interface DeliveryTariff {

    Money cost(Money goods);

    int days();

    /** Маркетинг считает тариф экспрессом — такие заказы считает отчёт. */
    default boolean express() {
        return false;
    }

    /**
     * Приписка к уведомлению о новом заказе.
     * Пусто — у тарифа нет обещания срока.
     */
    default Optional<String> arrivalNote() {
        return Optional.empty();
    }
}
