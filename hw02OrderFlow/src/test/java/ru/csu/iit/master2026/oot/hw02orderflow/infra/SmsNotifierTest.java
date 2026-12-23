package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

    private static Order order(String phone, String name, Money total) {
        Customer customer = new Customer(new CustomerId("c-1"), name,
                new Email("a@b.ru"), phone);
        return Order.builder()
                .customer(customer)
                .item("Товар", 1, total)
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void номер_уходит_без_плюса() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        new SmsNotifier(gateway).orderPlaced(order("+79000000001", "Анна", rubles(3490)));

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());
        assertThat(captor.getValue().msisdn()).isEqualTo("79000000001");
        assertThat(captor.getValue().body())
                .isEqualTo("Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.");
    }

    @Test
    void текст_длиннее_160_обрезается_до_157_плюс_три_точки() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        String longName = "А".repeat(200);
        new SmsNotifier(gateway).orderPlaced(order("+79000000001", longName, rubles(3490)));

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());
        assertThat(captor.getValue().body()).hasSize(160);
        assertThat(captor.getValue().body()).endsWith("...");
    }

    @Test
    void таймаут_превращается_в_NotificationFailedException_с_cause() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        when(gateway.submit(any())).thenThrow(new GatewayTimeoutException("timeout"));
        SmsNotifier notifier = new SmsNotifier(gateway);

        assertThatThrownBy(() -> notifier.orderPaid(order("+79000000001", "Анна", rubles(3490))))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void четыре_события_дают_тексты_из_таблицы() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        SmsNotifier notifier = new SmsNotifier(gateway);
        Order o = order("+79000000001", "Анна", rubles(3490));

        notifier.orderPlaced(o);
        notifier.orderPaid(o);
        notifier.orderShipped(o);
        notifier.orderCancelled(o, Money.ZERO);

        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway, times(4)).submit(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(SmsMessage::body)
                .containsExactly(
                        "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                        "Заказ ORD-1 оплачен",
                        "Заказ ORD-1 передан в доставку, срок 0 дн.",
                        "Заказ ORD-1 отменён");
    }
}