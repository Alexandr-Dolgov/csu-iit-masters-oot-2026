package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OrderStatusDeliveredTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private Order createTestOrder() {
        return Order.builder()
                .customer(anna)
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-TEST"));
    }

    @Test
    void canDeliverShippedOrder() {
        Order order = createTestOrder();
        order.pay();
        order.ship();

        order.deliver();

        assertEquals(OrderStatus.DELIVERED, order.status());
        assertTrue(order.status().paid());
        assertEquals("DELIVERED", String.valueOf(order.status()));
    }

    @Test
    void cannotDeliverNewOrder() {
        Order order = createTestOrder();

        assertThrows(IllegalStateException.class, order::deliver);
        assertEquals(OrderStatus.NEW, order.status());
    }

    @Test
    void cannotDeliverPaidButNotShippedOrder() {
        Order order = createTestOrder();
        order.pay();

        assertThrows(IllegalStateException.class, order::deliver);
        assertEquals(OrderStatus.PAID, order.status());
    }
}
