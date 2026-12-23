package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SmsNotifierTest {

    private SmsGatewayClient gateway;
    private SmsNotifier notifier;
    private Order order;

    @BeforeEach
    void setUp() {
        gateway = mock(SmsGatewayClient.class);
        notifier = new SmsNotifier(gateway);

        Customer anna = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );

        order = Order.builder()
                .customer(anna)
                .item("Товар", 1, Money.rubles(3490))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void все_события_с_текстами_смс() throws Exception {
        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);
        notifier.orderCancelled(order, Money.ZERO);

        ArgumentCaptor<SmsMessage> captor =
                ArgumentCaptor.forClass(SmsMessage.class);

        verify(gateway, times(4)).submit(captor.capture());

        var messages = captor.getAllValues();

        assertEquals(
                "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                messages.get(0).body()
        );

        assertEquals(
                "Заказ ORD-1 оплачен",
                messages.get(1).body()
        );

        assertEquals(
                "Заказ ORD-1 передан в доставку, срок 0 дн.",
                messages.get(2).body()
        );

        assertEquals(
                "Заказ ORD-1 отменён",
                messages.get(3).body()
        );
    }

    @Test
    void телефон_передаётся_без_плюса() throws Exception {
        notifier.orderPaid(order);

        ArgumentCaptor<SmsMessage> captor =
                ArgumentCaptor.forClass(SmsMessage.class);

        verify(gateway).submit(captor.capture());

        assertEquals(
                "79000000001",
                captor.getValue().msisdn()
        );
    }

    @Test
    void текст_сокращается_до_160_символов() throws Exception {
        Customer customer = new Customer(
                new CustomerId("c-2"),
                "А".repeat(200),
                new Email("test@example.ru"),
                "+79000000001"
        );

        Order longOrder = Order.builder()
                .customer(customer)
                .item("Товар", 1, Money.rubles(100))
                .delivery(new Pickup())
                .build(new OrderId("ORD-2"));

        notifier.orderPlaced(longOrder);

        ArgumentCaptor<SmsMessage> captor =
                ArgumentCaptor.forClass(SmsMessage.class);

        verify(gateway).submit(captor.capture());

        String body = captor.getValue().body();

        assertEquals(160, body.length());
        assertTrue(body.endsWith("..."));
    }

    @Test
    void исключение_преобразуется_с_сохранением_исходной_причины() throws Exception {
        GatewayTimeoutException timeout = new GatewayTimeoutException("Таймаут шлюза");

        doThrow(timeout)
                .when(gateway)
                .submit(any(SmsMessage.class));

        NotificationFailedException exception =
                assertThrows(
                        NotificationFailedException.class,
                        () -> notifier.orderPaid(order)
                );

        assertSame(timeout, exception.getCause());
    }
}
