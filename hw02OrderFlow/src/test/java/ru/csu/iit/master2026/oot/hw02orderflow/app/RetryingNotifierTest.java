package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class RetryingNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(
                    new CustomerId("c-1"),
                    "Анна",
                    new Email("anna@example.ru"),
                    "+79000000001"))
            .item("Кружка", 1, Money.rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @Test
    void retriesAfterTemporaryFailure() {
        Notifier inner = mock(Notifier.class);

        doThrow(new NotificationFailedException("Timeout"))
                .doNothing()
                .when(inner).orderPaid(order);

        Notifier notifier = new RetryingNotifier(inner, 3);

        notifier.orderPaid(order);

        verify(inner, times(2)).orderPaid(order);
    }

    @Test
    void stopsAfterMaximumAttempts() {
        Notifier inner = mock(Notifier.class);

        doThrow(new NotificationFailedException("Timeout"))
                .when(inner).orderPaid(order);

        Notifier notifier = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class);

        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void doesNotRetryOtherExceptions() {
        Notifier inner = mock(Notifier.class);

        doThrow(new IllegalStateException("Ошибка"))
                .when(inner).orderPaid(order);

        Notifier notifier = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(IllegalStateException.class);

        verify(inner, times(1)).orderPaid(order);
    }

    @Test
    void rejectsInvalidAttemptCount() {
        Notifier inner = mock(Notifier.class);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}