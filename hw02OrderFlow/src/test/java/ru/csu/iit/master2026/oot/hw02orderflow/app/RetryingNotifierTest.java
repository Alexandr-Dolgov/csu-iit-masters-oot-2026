package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private final Notifier inner = mock(Notifier.class);
    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @Test
    void повторяет_после_NotificationFailedException() {
        NotificationFailedException failure = new NotificationFailedException("сбой");
        doThrow(failure).doThrow(failure).doNothing().when(inner).orderPlaced(order);

        new RetryingNotifier(inner, 3).orderPlaced(order);

        verify(inner, times(3)).orderPlaced(order);
    }

    @Test
    void после_последней_неудачи_пробрасывает_последнее_исключение() {
        NotificationFailedException first = new NotificationFailedException("первый сбой");
        NotificationFailedException second = new NotificationFailedException("второй сбой");
        NotificationFailedException last = new NotificationFailedException("последний сбой");
        doThrow(first).doThrow(second).doThrow(last).when(inner).orderPaid(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 3).orderPaid(order))
                .isSameAs(last);
        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void maxAttempts_один_не_повторяет() {
        NotificationFailedException failure = new NotificationFailedException("сбой");
        doThrow(failure).when(inner).orderPlaced(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 1).orderPlaced(order))
                .isSameAs(failure);
        verify(inner, times(1)).orderPlaced(order);
    }

    @Test
    void другое_исключение_не_повторяет() {
        IllegalStateException other = new IllegalStateException("не то");
        doThrow(other).when(inner).orderShipped(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 5).orderShipped(order))
                .isSameAs(other);
        verify(inner, times(1)).orderShipped(order);
    }

    @Test
    void maxAttempts_ноль_запрещён() {
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void повторяет_orderCancelled_и_передаёт_refund() {
        NotificationFailedException failure = new NotificationFailedException("сбой");
        doThrow(failure).doNothing().when(inner).orderCancelled(order, rubles(350));

        new RetryingNotifier(inner, 3).orderCancelled(order, rubles(350));

        verify(inner, times(2)).orderCancelled(order, rubles(350));
    }

    @Test
    void отрицательный_maxAttempts_запрещён() {
        assertThatThrownBy(() -> new RetryingNotifier(inner, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

}