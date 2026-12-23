package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private final Order order = Order.builder()
            .customer(anna)
            .item("Товар", 1, rubles(3490))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @Test
    void неположительное_число_попыток_вызывает_исключение() {
        Notifier inner = mock(Notifier.class);
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryingNotifier(inner, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void при_успехе_повторных_вызовов_нет() {
        Notifier inner = mock(Notifier.class);
        RetryingNotifier retrying = new RetryingNotifier(inner, 3);

        retrying.orderPlaced(order);

        verify(inner, times(1)).orderPlaced(order);
    }

    @Test
    void повтор_при_NotificationFailedException_до_успеха() {
        Notifier inner = mock(Notifier.class);
        doThrow(new NotificationFailedException("Сбой 1"))
                .doThrow(new NotificationFailedException("Сбой 2"))
                .doNothing()
                .when(inner).orderPlaced(order);

        RetryingNotifier retrying = new RetryingNotifier(inner, 3);
        retrying.orderPlaced(order);

        verify(inner, times(3)).orderPlaced(order);
    }

    @Test
    void превышение_количества_попыток_пробрасывает_исключение() {
        Notifier inner = mock(Notifier.class);
        doThrow(new NotificationFailedException("Сбой"))
                .when(inner).orderPaid(order);

        RetryingNotifier retrying = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> retrying.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasMessage("Сбой");

        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void другие_исключения_не_повторяются() {
        Notifier inner = mock(Notifier.class);
        doThrow(new IllegalStateException("Другая ошибка"))
                .when(inner).orderShipped(order);

        RetryingNotifier retrying = new RetryingNotifier(inner, 3);

        assertThatThrownBy(() -> retrying.orderShipped(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Другая ошибка");

        verify(inner, times(1)).orderShipped(order);
    }

    @Test
    void интеграция_с_SmsNotifier_и_шлюзом_падающим_каждый_второй_раз() {
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        Notifier smsNotifier = new SmsNotifier(gateway);
        Notifier retryingNotifier = new RetryingNotifier(smsNotifier, 3);

        // 3 уведомления подряд доходят все, шлюз вызывается 5 раз
        retryingNotifier.orderPlaced(order);   // вызов 1 (OK)
        retryingNotifier.orderPaid(order);     // вызов 2 (fail), вызов 3 (OK)
        retryingNotifier.orderShipped(order);  // вызов 4 (fail), вызов 5 (OK)

        // Проверяем 4-е событие (отмена): вызов 6 (fail), вызов 7 (OK)
        retryingNotifier.orderCancelled(order, Money.ZERO);
    }
}