package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Чайник", 1, rubles(2490))
            .item("Кружка", 2, rubles(350))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    @Test
    void меньше_одной_попытки_запрещено() {
        Notifier inner = mock(Notifier.class);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryingNotifier(inner, -3))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void повторяет_при_NotificationFailedException_до_успеха() {
        Notifier inner = mock(Notifier.class);
        doThrow(new NotificationFailedException("сбой 1"))
                .doThrow(new NotificationFailedException("сбой 2"))
                .doNothing()
                .when(inner).orderPaid(order);

        new RetryingNotifier(inner, 3).orderPaid(order);

        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void после_исчерпания_попыток_пробрасывает_последнее_исключение() {
        NotificationFailedException last = new NotificationFailedException("последний сбой");
        Notifier inner = mock(Notifier.class);
        doThrow(new NotificationFailedException("сбой 1"))
                .doThrow(last)
                .when(inner).orderShipped(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 2).orderShipped(order))
                .isSameAs(last);

        verify(inner, times(2)).orderShipped(order);
    }

    @Test
    void другое_исключение_пробрасывается_сразу_без_повтора() {
        Notifier inner = mock(Notifier.class);
        doThrow(new IllegalStateException("ошибка данных"))
                .when(inner).orderPlaced(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 5).orderPlaced(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("ошибка данных");

        verify(inner, times(1)).orderPlaced(order);
    }

    @Test
    void работает_на_всех_событиях_и_не_повторяет_при_успехе() {
        AtomicInteger calls = new AtomicInteger();
        Notifier inner = new Notifier() {
            @Override public void orderPlaced(Order o) { calls.incrementAndGet(); }
            @Override public void orderPaid(Order o) { calls.incrementAndGet(); }
            @Override public void orderShipped(Order o) { calls.incrementAndGet(); }
            @Override public void orderCancelled(Order o, Money refund) { calls.incrementAndGet(); }
        };
        Notifier retrying = new RetryingNotifier(inner, 3);

        retrying.orderPlaced(order);
        retrying.orderPaid(order);
        retrying.orderShipped(order);
        retrying.orderCancelled(order, Money.ZERO);

        assertThat(calls.get()).isEqualTo(4);
    }
}
