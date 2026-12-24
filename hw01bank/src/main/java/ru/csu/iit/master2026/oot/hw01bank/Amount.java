package ru.csu.iit.master2026.oot.hw01bank;

public record Amount(long kopecks) {
    public static final Amount ZERO = new Amount(0);

    public Amount {
        if (kopecks < 0) {
            throw new IllegalArgumentException("Сумма не может быть отрицательной");
        }
    }

    public static Amount rubles(long rubles) {
        return new Amount(rubles * 100);
    }

    public Amount plus(Amount other) {
        return new Amount(this.kopecks + other.kopecks);
    }

    public Amount minus(Amount other) {
        if (this.kopecks < other.kopecks) {
            throw new IllegalArgumentException("Результат вычитания меньше нуля");
        }
        return new Amount(this.kopecks - other.kopecks);
    }

    public boolean isAtLeast(Amount other) {
        return this.kopecks >= other.kopecks;
    }

    @Override
    public String toString() {
        return String.format("%d.%02d руб.", kopecks / 100, kopecks % 100);
    }
}