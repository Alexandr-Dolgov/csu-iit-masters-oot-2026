package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Objects;

public final class Amount {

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
        return new Amount(Math.addExact(this.kopecks, other.kopecks));
    }

    /** @throws IllegalArgumentException если результат меньше нуля */
    public Amount minus(Amount other) {
        // Если вычитаем больше, чем есть, конструктор кинет IllegalArgumentException
        return new Amount(Math.subtractExact(this.kopecks, other.kopecks));
    }

    public boolean isAtLeast(Amount other) {
        return this.kopecks >= other.kopecks;
    }

    /** Например, {@code 1234.05 руб.} */
    @Override
    public String toString() {
        return "%d.%02d руб.".formatted(kopecks / 100, kopecks % 100);
    }

    // Для значимых объектов обязательно нужно переопределить equals и hashCode!
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Amount amount = (Amount) o;
        return kopecks == amount.kopecks;
    }

    @Override
    public int hashCode() {
        return Objects.hash(kopecks);
    }
}
