package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.RetryingNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class SmsNotifierTest {

    private final SmsGatewayClient gateway = mock(SmsGatewayClient.class);
    private final SmsNotifier sms = new SmsNotifier(gateway);
    private Order order;

    @BeforeEach
    void prepareOrder() {
        order = order("Анна");
    }

    @Test
    void sendsAllEventsWithGatewayFormatting() throws Exception {
        sms.orderPlaced(order);
        sms.orderPaid(order);
        sms.orderShipped(order);
        sms.orderCancelled(order, Money.ZERO);

        var calls = inOrder(gateway);
        calls.verify(gateway).submit(message("Анна, заказ ORD-1 принят. Сумма: 3490.00 руб."));
        calls.verify(gateway).submit(message("Заказ ORD-1 оплачен"));
        calls.verify(gateway).submit(message("Заказ ORD-1 передан в доставку, срок 3 дн."));
        calls.verify(gateway).submit(message("Заказ ORD-1 отменён"));
        calls.verifyNoMoreInteractions();
    }

    @Test
    void truncatesOnlyWhenTextExceeds160Characters() throws Exception {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        String name = "А".repeat(160 - suffix.length());
        sms.orderPlaced(order(name));
        sms.orderPlaced(order(name + "А"));
        verify(gateway).submit(message(name + suffix));
        verify(gateway).submit(message((name + "А" + suffix).substring(0, 157) + "..."));
    }

    @Test
    void retriesTimeoutAndPreservesCauseWhenAttemptsRunOut() throws Exception {
        var timeout = new GatewayTimeoutException("Таймаут");
        when(gateway.submit(any())).thenThrow(timeout).thenReturn("MSG-1");
        Notifier notifier = new RetryingNotifier(sms, 2);
        notifier.orderPaid(order);
        verify(gateway, times(2)).submit(any());

        reset(gateway);
        when(gateway.submit(any())).thenThrow(timeout);
        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .satisfies(e -> assertThat(e.getCause()).isSameAs(timeout));
        verify(gateway, times(2)).submit(any());
    }

    @Test
    void doesNotRetryOtherExceptions() {
        Notifier inner = mock(Notifier.class);
        var failure = new IllegalStateException();
        doThrow(failure).when(inner).orderShipped(order);
        assertThatThrownBy(() -> new RetryingNotifier(inner, 3).orderShipped(order)).isSameAs(failure);
        verify(inner).orderShipped(order);
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0)).isInstanceOf(IllegalArgumentException.class);
    }

    private static SmsMessage message(String text) {
        return new SmsMessage("79000000001", text);
    }

    private static Order order(String name) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), name, new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(3190))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }
}
