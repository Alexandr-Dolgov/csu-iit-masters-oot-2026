package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class LoyaltyPointsTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private Order createOrder() {
        return Order.builder()
                .customer(anna)
                .item("LAPTOP", 1, rubles(64990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }

    private Clock clock(String date) {
        return Clock.fixed(
                Instant.parse(date),
                ZoneId.of("Asia/Yekaterinburg")
        );
    }

    @Test
    void начисляетОдинПроцентПослеДоставки() {
        LoyaltyPoints points = new LoyaltyPoints(
                clock("2026-12-10T05:00:00Z")
        );
        Order order = createOrder();

        points.onOrderShipped(new OrderShipped(order));

        assertEquals(order.total().percent(1), points.balance(anna.id()));
    }

    @Test
    void начисленияДействуютВТечение365Дней() {
        LoyaltyPoints points = new LoyaltyPoints(
                clock("2026-12-10T05:00:00Z")
        );
        Order order = createOrder();

        points.onOrderShipped(new OrderShipped(order));

        assertEquals(
                order.total().percent(1),
                points.balanceAt(anna.id(), LocalDate.of(2027, 12, 9))
        );
    }

    @Test
    void начислениеИстекаетЧерез365Дней() {
        LoyaltyPoints points = new LoyaltyPoints(
                clock("2026-12-10T05:00:00Z")
        );
        Order order = createOrder();

        points.onOrderShipped(new OrderShipped(order));

        assertEquals(
                order.total().percent(1),
                points.balanceAt(anna.id(), LocalDate.of(2027, 12, 9))
        );

        assertEquals(
                Money.ZERO,
                points.balanceAt(anna.id(), LocalDate.of(2027, 12, 10))
        );
    }
}