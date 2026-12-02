package ru.csu.iit.master2026.oot.hw01bank;

import java.util.Locale;

public record Amount(long kopecks) {

    public static final Amount ZERO = new Amount(0);

    public Amount {
        if (kopecks < 0) {
            throw new IllegalArgumentException(
                    "Сумма не может быть отрицательной");
        }
    }

    public static Amount rubles(long rubles) {
        if (rubles < 0) {
            throw new IllegalArgumentException(
                    "Сумма не может быть отрицательной");
        }

        return new Amount(
                Math.multiplyExact(rubles, 100));
    }

    public Amount plus(Amount other) {
        return new Amount(
                Math.addExact(kopecks, other.kopecks));
    }

    public Amount minus(Amount other) {
        return new Amount(kopecks - other.kopecks);
    }

    public boolean isAtLeast(Amount other) {
        return kopecks >= other.kopecks;
    }

    @Override
    public String toString() {
        return String.format(
                Locale.ROOT,
                "%d.%02d руб.",
                kopecks / 100,
                kopecks % 100
        );
    }
}