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
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RetryingNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, Money.rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));
    private final NotificationFailedException failure = new NotificationFailedException("нет связи");
    private final Notifier inner = mock(Notifier.class);

    @Test
    void успех_с_первого_раза_без_повторов() {
        new RetryingNotifier(inner, 3).orderPaid(order);

        verify(inner, times(1)).orderPaid(order);
    }

    @Test
    void сбой_повторяется_до_успеха() {
        doThrow(failure).doThrow(failure).doNothing().when(inner).orderCancelled(order, Money.rubles(350));

        new RetryingNotifier(inner, 3).orderCancelled(order, Money.rubles(350));

        verify(inner, times(3)).orderCancelled(order, Money.rubles(350));
    }

    @Test
    void после_последней_попытки_исключение_пробрасывается() {
        doThrow(failure).when(inner).orderPlaced(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 3).orderPlaced(order)).isSameAs(failure);
        verify(inner, times(3)).orderPlaced(order);
    }

    @Test
    void чужое_исключение_не_повторяется() {
        doThrow(new IllegalStateException("ошибка в коде")).when(inner).orderShipped(order);

        assertThatThrownBy(() -> new RetryingNotifier(inner, 3).orderShipped(order))
                .isInstanceOf(IllegalStateException.class);
        verify(inner, times(1)).orderShipped(order);
    }

    @Test
    void попыток_не_меньше_одной() {
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0)).isInstanceOf(IllegalArgumentException.class);
        new RetryingNotifier(inner, 1).orderPaid(order);
        verify(inner).orderPaid(order);
    }

    @Test
    void вместе_с_адаптером_три_уведомления_за_пять_вызовов_шлюза() throws Exception {
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        Notifier sms = new RetryingNotifier(new SmsNotifier(gateway), 3);

        sms.orderPlaced(order);
        sms.orderPaid(order);
        sms.orderShipped(order);

        // Три сообщения доставлены; вызовов было пять, значит шестой — чётный — упадёт
        assertThatThrownBy(() -> gateway.submit(new SmsMessage("79000000001", "шестой вызов")))
                .hasMessageContaining("вызов 6");
        assertThat(gateway.submit(new SmsMessage("79000000001", "седьмой"))).isEqualTo("MSG-4");
    }
}
