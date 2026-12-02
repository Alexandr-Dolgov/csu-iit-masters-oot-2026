package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.ConsoleNotifier;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.junit.jupiter.api.Assertions.*;

class ReturnOrderTest {

    @Test
    void returnShippedOrder() {
        InMemoryOrderRepository repo = new InMemoryOrderRepository();
        Notifier notifier = new ConsoleNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repo, notifier);

        CustomerId annaId = new CustomerId("CUST-1");
        Customer anna = new Customer(annaId, "Анна", new Email("anna@example.ru"), "79001234567");

        Order shipped = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, Money.rubles(350)).delivery(new Pickup()));
        shipped.pay();
        shipped.ship();

        ReturnOrder returnOrder = new ReturnOrder(repo, notifier);
        returnOrder.returnOrder(shipped.id());

        assertEquals(OrderStatus.RETURNED, shipped.status());
        assertFalse(shipped.status().paid()); // Возвращённый заказ не оплачен
    }

    @Test
    void cannotReturnNewOrder() {
        InMemoryOrderRepository repo = new InMemoryOrderRepository();
        Notifier notifier = new ConsoleNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repo, notifier);

        CustomerId annaId = new CustomerId("CUST-2");
        Customer anna = new Customer(annaId, "Анна", new Email("anna@example.ru"), "79001234567");

        Order newOrder = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, Money.rubles(350)).delivery(new Pickup()));

        ReturnOrder returnOrder = new ReturnOrder(repo, notifier);
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> returnOrder.returnOrder(newOrder.id()));

        assertTrue(ex.getMessage().contains("вернуть"));
        assertEquals(OrderStatus.NEW, newOrder.status()); // Статус не изменился
    }
}