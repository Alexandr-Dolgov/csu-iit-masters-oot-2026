package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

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
            throw new IllegalArgumentException("Сумма не может быть отрицательной: " + kopecks);
        }
    }

    public static Amount rubles(long rubles) {
        if (rubles < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной: " + rubles);
        }
        return new Amount(Math.multiplyExact(rubles, 100L));
    }

    public Amount plus(Amount other) {
        Objects.requireNonNull(other);
        return new Amount(Math.addExact(kopecks, other.kopecks));
    }

    /** @throws IllegalArgumentException если результат меньше нуля */
    public Amount minus(Amount other) {
        Objects.requireNonNull(other);
        if (kopecks < other.kopecks) {
            throw new IllegalArgumentException("Результат меньше нуля: " + this + " - " + other);
        }
        return new Amount(kopecks - other.kopecks);
    }

    public boolean isAtLeast(Amount other) {
        Objects.requireNonNull(other);
        return kopecks >= other.kopecks;
    }

    /** Например, {@code 1234.05 руб.} */
    @Override
    public String toString() {
        return "%d.%02d руб.".formatted(kopecks / 100, kopecks % 100);
    }
}
