package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

    private final SmsGatewayClient gateway = mock(SmsGatewayClient.class);
    private final SmsNotifier smsNotifier = new SmsNotifier(gateway);

    private final Customer anna = new Customer(
            new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private final Order order = Order.builder()
            .customer(anna)
            .item("Товар", 1, rubles(3490))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @Test
    void orderPlaced_отправляет_sms_без_плюса_в_номере() throws Exception {
        smsNotifier.orderPlaced(order);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());

        SmsMessage msg = captor.getValue();
        assertThat(msg.msisdn()).isEqualTo("79000000001");
        assertThat(msg.body()).isEqualTo("Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.");
    }

    @Test
    void orderPaid_отправляет_sms() throws Exception {
        smsNotifier.orderPaid(order);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());

        assertThat(captor.getValue().body()).isEqualTo("Заказ ORD-1 оплачен");
    }

    @Test
    void orderShipped_отправляет_sms_со_сроком() throws Exception {
        Order shippedOrder = Order.builder()
                .customer(anna)
                .item("Товар", 1, rubles(1000))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        smsNotifier.orderShipped(shippedOrder);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());

        assertThat(captor.getValue().body()).isEqualTo("Заказ ORD-1 передан в доставку, срок 3 дн.");
    }

    @Test
    void orderCancelled_отправляет_sms() throws Exception {
        smsNotifier.orderCancelled(order, Money.ZERO);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());

        assertThat(captor.getValue().body()).isEqualTo("Заказ ORD-1 отменён");
    }

    @Test
    void длинное_сообщение_обрезается_до_160_символов() throws Exception {
        String longName = "A".repeat(200);
        Customer longCustomer = new Customer(
                new CustomerId("c-2"), longName,
                new Email("a@example.ru"), "79000000001");

        Order longOrder = Order.builder()
                .customer(longCustomer)
                .item("Товар", 1, rubles(100))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));

        smsNotifier.orderPlaced(longOrder);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());

        SmsMessage msg = captor.getValue();
        assertThat(msg.body()).hasSize(160);
        assertThat(msg.body()).endsWith("...");
    }

    @Test
    void таймаут_шлюза_превращается_в_NotificationFailedException() throws Exception {
        GatewayTimeoutException timeout = new GatewayTimeoutException("Timeout");
        when(gateway.submit(any())).thenThrow(timeout);

        assertThatThrownBy(() -> smsNotifier.orderPlaced(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCause(timeout);
    }
}