package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class BroadcastNotifierTest {

    private final Clock clock = TestClocks.DEC_10;

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private final List<OrderItem> laptop = List.of(
            new OrderItem("Ноутбук", 1, rubles(64990))
    );

    private Order createOrder() {
        return Order.builder()
                .customer(anna)
                .items(laptop)
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void рассылаетВсемУчастникам() {
        Notifier first = mock(Notifier.class);
        Notifier second = mock(Notifier.class);
        Order order = createOrder();

        BroadcastNotifier notifier =
                new BroadcastNotifier(List.of(first, second), clock);

        notifier.orderPaid(order);

        verify(first).orderPaid(order);
        verify(second).orderPaid(order);
        assertTrue(notifier.failures().isEmpty());
    }

    @Test
    void продолжаетРассылкуПослеОшибкиУчастника() {
        Notifier first = mock(Notifier.class);
        Notifier second = mock(Notifier.class);
        Notifier third = mock(Notifier.class);

        RuntimeException failure = new RuntimeException("Шлюз не ответил");
        doThrow(failure).when(second).orderPaid(any());

        Order order = createOrder();

        BroadcastNotifier notifier =
                new BroadcastNotifier(List.of(first, second, third), clock);

        NotificationFailedException exception = assertThrows(
                NotificationFailedException.class,
                () -> notifier.orderPaid(order)
        );

        assertSame(failure, exception.getCause());

        verify(first).orderPaid(order);
        verify(second).orderPaid(order);
        verify(third).orderPaid(order);

        assertEquals(
                List.of("2026-12-10 10:00:00 orderPaid ORD-1 #2: Шлюз не ответил"),
                notifier.failures()
        );
    }

    @Test
    void запрещаетПустойСписокУчастников() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new BroadcastNotifier(List.of(), clock)
        );
    }
}