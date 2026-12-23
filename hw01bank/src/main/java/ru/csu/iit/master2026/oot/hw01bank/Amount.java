package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

/**
 * Сумма операции в рублях, хранится в копейках.
 *
 * <p>Значимый объект: неизменяемый, равенство по значению, отрицательной суммы не бывает.
 * Класс можно превратить в запись — сигнатуры ниже при этом должны остаться.
 */
public final class Amount{

    public static final Amount ZERO = new Amount(0);
    private final long kopecks;

    /** @throws IllegalArgumentException если {@code kopecks < 0} */
    public Amount(long kopecks) {
        if (kopecks < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной: " + kopecks);
        }
        this.kopecks = kopecks;
    }

    public static Amount rubles(long rubles) {
        return new Amount(Math.multiplyExact(rubles, 100));
    }

    public long kopecks() {
        return kopecks;
    }

    public Amount plus(Amount other) {
        return new Amount(Math.addExact(kopecks, other.kopecks));
    }

    /** @throws IllegalArgumentException если результат меньше нуля */
    public Amount minus(Amount other) {
        long result = (Math.subtractExact(kopecks, other.kopecks));
        if (result < 0) {
            throw new IllegalArgumentException("Результат не может быть отрицательной: " + result);
        }
        return new Amount(result);
    }

    public boolean isAtLeast(Amount other) {
        return kopecks >= other.kopecks;
    }

    /** Например, {@code 1234.05 руб.} */
    @Override
    public String toString() {
        return "%d.%02d руб.".formatted(kopecks / 100, kopecks % 100);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Amount amount = (Amount) o;
        return kopecks == amount.kopecks;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(kopecks);
    }
}
