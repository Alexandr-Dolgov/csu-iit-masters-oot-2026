package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AmountTest {

    @Test
    void сумма_не_может_быть_отрицательной() {
        assertThrows(IllegalArgumentException.class, () -> Amount.rubles(-1L));
    }

    @Test
    void вычитание_с_отрицательным_результатом_бросает_исключение() {
        Amount lesser = Amount.rubles(5);
        Amount bigger = Amount.rubles(10);
        assertThrows(IllegalArgumentException.class, () -> lesser.minus(bigger));
    }

    @Test
    void сложение_сумм_корректно() {
        assertEquals(Amount.rubles(15), Amount.rubles(10).plus(Amount.rubles(5)));
        assertEquals(Amount.ZERO, Amount.ZERO.plus(Amount.ZERO));
    }

    @Test
    void минимум_из_двух_сумм() {
        assertEquals(Amount.rubles(3), Amount.min(Amount.rubles(3), Amount.rubles(7)));
    }
}
