package ru.csu.iit.master2026.oot.class07base.hexagonal.core;

/** Продажа так, как её понимает ядро. Возврат — отрицательная сумма. */
public record Sale(String customer, long kopecks) {
}
