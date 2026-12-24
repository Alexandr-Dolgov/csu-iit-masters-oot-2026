package ru.csu.iit.master2026.oot.hw01bank;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AmountTest {

    @Test
    void createsAmountFromRubles() {
        Amount amount = Amount.rubles(10);
        assertEquals(1000, amount.kopecks());
        assertEquals("10.00 руб.", amount.toString());
    }

    @Test
    void addsAmounts() {
        Amount a = Amount.rubles(5);
        Amount b = Amount.rubles(3);
        assertEquals(Amount.rubles(8), a.plus(b));
    }

    @Test
    void subtractsAmounts() {
        Amount a = Amount.rubles(5);
        Amount b = Amount.rubles(3);
        assertEquals(Amount.rubles(2), a.minus(b));
    }

    @Test
    void throwsOnNegativeCreation() {
        assertThrows(IllegalArgumentException.class, () -> new Amount(-1));
    }

    @Test
    void throwsOnNegativeSubtraction() {
        Amount a = Amount.rubles(3);
        Amount b = Amount.rubles(5);
        assertThrows(IllegalArgumentException.class, () -> a.minus(b));
    }
}