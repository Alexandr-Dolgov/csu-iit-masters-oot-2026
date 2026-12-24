package ru.csu.iit.master2026.oot.class01orderflow.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SameDayDeliveryTest {
    @Test
    void sameDayCosts900AndZeroDays() {
        SameDayDelivery d = new SameDayDelivery();
        assertEquals(Money.rubles(900), d.cost(Money.rubles(350)));
        assertEquals(Money.rubles(900), d.cost(Money.rubles(100_000)));
        assertEquals(0, d.days());
        assertTrue(d.isExpress());
        assertEquals("привезём сегодня.", d.expressPromise());
    }

}
