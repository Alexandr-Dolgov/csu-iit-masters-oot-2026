package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RetryingNotifierTest {

    private Notifier inner;
    private RetryingNotifier notifier;
    private Order order;

    @BeforeEach
    void setUp() {
        inner = mock(Notifier.class);
        notifier = new RetryingNotifier(inner, 3);

        Customer anna = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );

        order = Order.builder()
                .customer(anna)
                .item("Товар", 1, Money.rubles(3490))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void уведомление_отправляется_с_первой_попытки() {
        notifier.orderPlaced(order);

        verify(inner, times(1)).orderPlaced(order);
    }

    @Test
    void после_ошибки_происходит_повторная_попытка() {
        doThrow(new NotificationFailedException("Ошибка", null))
                .doNothing()
                .when(inner).orderPlaced(order);

        notifier.orderPlaced(order);

        verify(inner, times(2)).orderPlaced(order);
    }

    @Test
    void после_нескольких_ошибок_уведомление_успешно_отправляется() {
        doThrow(new NotificationFailedException("Ошибка 1", null))
                .doThrow(new NotificationFailedException("Ошибка 2", null))
                .doNothing()
                .when(inner).orderPlaced(order);

        notifier.orderPlaced(order);

        verify(inner, times(3)).orderPlaced(order);
    }

    @Test
    void исключение_пробрасывается_наружу() {
        NotificationFailedException failure =
                new NotificationFailedException("Ошибка отправки", null);

        doThrow(failure)
                .when(inner).orderPlaced(order);

        NotificationFailedException thrown = assertThrows(
                NotificationFailedException.class,
                () -> notifier.orderPlaced(order)
        );

        assertSame(failure, thrown);
        verify(inner, times(3)).orderPlaced(order);
    }

    @Test
    void другие_исключения_не_приводят_к_повторной_попытке() {
        IllegalStateException failure =
                new IllegalStateException("Другая ошибка");

        doThrow(failure)
                .when(inner).orderPlaced(order);

        IllegalStateException thrown = assertThrows(
                IllegalStateException.class,
                () -> notifier.orderPlaced(order)
        );

        assertSame(failure, thrown);
        verify(inner, times(1)).orderPlaced(order);
    }
}
