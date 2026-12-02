package ru.csu.iit.master2026.oot.hw01bank;

import java.math.BigDecimal;

/**
 * Сумма операции в рублях, хранится в копейках.
 *
 * <p>Значимый объект: неизменяемый, равенство по значению, отрицательной суммы не бывает.
 * Класс можно превратить в запись — сигнатуры ниже при этом должны остаться.
 */
public record Amount(long kopecks) {

    public static final Amount ZERO = new Amount(0);

    /** @throws IllegalArgumentException если {@code kopecks < 0} */
    public Amount {
        if (kopecks < 0) {
            throw new IllegalArgumentException("Отрицательная сумма");
        }
    }
    public static Amount rubles(long rubles) {
        return new Amount(Math.multiplyExact(rubles, 100L));
    }

    public Amount plus(Amount other) {
        return new Amount(Math.addExact(kopecks, other.kopecks));
    }

    /** @throws IllegalArgumentException если результат меньше нуля */
    public Amount minus(Amount other) {
        return new Amount(kopecks - other.kopecks);
    }

    public boolean isAtLeast(Amount other) {
        return kopecks >= other.kopecks;
    }

    @Override
    public String toString() {
        return BigDecimal.valueOf(kopecks, 2).toPlainString() + " руб.";
    }
}
