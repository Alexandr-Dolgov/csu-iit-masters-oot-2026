package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import java.util.Optional;

/**
 * Тариф доставки: сколько стоит и сколько дней везти.
 *
 * <p>Паттерн «Стратегия»: {@link Order} — контекст, тариф — сменяемый алгоритм.
 * Новый тариф — новый класс; код, который считает доставку, при этом не меняется.
 */
public interface DeliveryTariff {

    Money cost(Money goods);

    int days();

    default Optional<String> notice() { return Optional.empty(); }

    default boolean isExpress() { return false; }
}
