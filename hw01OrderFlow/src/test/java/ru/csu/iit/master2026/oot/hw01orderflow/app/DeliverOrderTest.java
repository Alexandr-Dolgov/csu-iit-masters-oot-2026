package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;
import static org.junit.jupiter.api.Assertions.*;

class DeliverOrderTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void deliverOrderUpdatesStatusAndNotifies() {

        OrderRepository repo = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();
        DeliverOrder deliverOrder = new DeliverOrder(repo, notifier);

        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-DEL"));
        order.pay();
        order.ship();
        repo.save(order);


        deliverOrder.deliver(new OrderId("ORD-DEL"));


        Order updatedOrder = repo.find(new OrderId("ORD-DEL")).orElseThrow();
        assertEquals(OrderStatus.DELIVERED, updatedOrder.status());


    }
}
