package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class RetryingNotifierTest {

    private Order createOrder() {
        Customer customer = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );

        return Order.builder()
                .customer(customer)
                .item("Товар", 1, Money.rubles(100))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void повторяет_попытку_после_ошибки() {
        Notifier inner = mock(Notifier.class);
        Order order = createOrder();

        doThrow(new NotificationFailedException("Сбой"))
                .doNothing()
                .when(inner).orderPaid(order);

        RetryingNotifier notifier = new RetryingNotifier(inner, 3);

        notifier.orderPaid(order);

        verify(inner, times(2)).orderPaid(order);
    }

    @Test
    void выбрасывает_ошибку_после_всех_попыток() {
        Notifier inner = mock(Notifier.class);
        Order order = createOrder();

        doThrow(new NotificationFailedException("Сбой"))
                .when(inner).orderPaid(order);

        RetryingNotifier notifier = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class);

        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void не_повторяет_при_другом_исключении() {
        Notifier inner = mock(Notifier.class);
        Order order = createOrder();

        doThrow(new IllegalStateException("Другая ошибка"))
                .when(inner).orderPaid(order);

        RetryingNotifier notifier = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(IllegalStateException.class);

        verify(inner, times(1)).orderPaid(order);
    }

    @Test
    void запрещает_меньше_одной_попытки() {
        Notifier inner = mock(Notifier.class);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
