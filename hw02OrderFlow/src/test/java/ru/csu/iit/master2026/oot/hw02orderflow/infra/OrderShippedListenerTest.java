package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import static org.mockito.Mockito.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderShippedListenerTest {

    @Test
    void передаётУведомлениеОДоставкеВNotifier() {
        Notifier notifier = mock(Notifier.class);
        Order order = createOrder();

        OrderShippedListener listener = new OrderShippedListener(notifier);
        listener.onOrderShipped(new OrderShipped(order));

        verify(notifier).orderShipped(order);
    }

    private Order createOrder() {
        Customer customer = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );

        return Order.builder()
                .customer(customer)
                .items(java.util.List.of(
                        new OrderItem("Ноутбук", 1, rubles(64990))
                ))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }
}