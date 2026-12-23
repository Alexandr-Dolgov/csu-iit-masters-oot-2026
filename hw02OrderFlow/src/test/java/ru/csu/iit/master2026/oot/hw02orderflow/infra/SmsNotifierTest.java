package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.RetryingNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class SmsNotifierTest {

    private final SmsGatewayClient gateway = mock(SmsGatewayClient.class);
    private final Notifier sms = new SmsNotifier(gateway);
    private final Order order = order("Анна");

    private Order order(String name) {
        Customer customer = new Customer(new CustomerId("c-1"), name, new Email("a@example.ru"), "+79000000001");
        return Order.builder().customer(customer).item("Чайник", 1, Money.rubles(2990))
                .delivery(new ExpressDelivery()).build(new OrderId("ORD-1"));
    }

    @Test
    void sendsAllEventsWithGatewayPhoneNumber() throws GatewayTimeoutException {
        sms.orderPlaced(order);
        sms.orderPaid(order);
        sms.orderShipped(order);
        sms.orderCancelled(order, order.total());

        var messages = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway, times(4)).submit(messages.capture());
        assertThat(messages.getAllValues()).containsExactly(
                new SmsMessage("79000000001", "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб."),
                new SmsMessage("79000000001", "Заказ ORD-1 оплачен"),
                new SmsMessage("79000000001", "Заказ ORD-1 передан в доставку, срок 1 дн."),
                new SmsMessage("79000000001", "Заказ ORD-1 отменён"));
    }

    @Test
    void truncatesOnlyOverlongMessages() throws GatewayTimeoutException {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        String name = "А".repeat(160 - suffix.length());
        sms.orderPlaced(order(name));
        sms.orderPlaced(order(name + "Б"));

        verify(gateway).submit(new SmsMessage("79000000001", name + suffix));
        verify(gateway).submit(new SmsMessage("79000000001", (name + "Б" + suffix).substring(0, 157) + "..."));
    }

    @Test
    void retriesOnlyFailedCalls() throws GatewayTimeoutException {
        var flaky = spy(new SmsGatewayClient(2));
        var notifier = new RetryingNotifier(new SmsNotifier(flaky), 3);
        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);
        verify(flaky, times(5)).submit(any());
    }

    @Test
    void lastTimeoutIsPreserved() throws GatewayTimeoutException {
        var last = new GatewayTimeoutException("timeout");
        when(gateway.submit(any())).thenThrow(new GatewayTimeoutException("first"), last);
        var notifier = new RetryingNotifier(sms, 2);
        assertThatThrownBy(() -> notifier.orderCancelled(order, Money.ZERO))
                .isInstanceOf(NotificationFailedException.class).hasCause(last);
        verify(gateway, times(2)).submit(any());
    }

    @Test
    void invalidAttemptsAndUnrelatedErrorsAreNotRetried() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RetryingNotifier(sms, 0));
        Notifier inner = mock(Notifier.class);
        doThrow(new IllegalStateException()).when(inner).orderPaid(order);
        assertThatIllegalStateException().isThrownBy(() -> new RetryingNotifier(inner, 3).orderPaid(order));
        verify(inner).orderPaid(order);
    }
}
