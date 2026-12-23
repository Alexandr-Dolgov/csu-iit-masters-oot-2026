package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class SmsNotifierTest {

    private SmsGatewayClient gateway;
    private SmsNotifier notifier;
    private Order order;

    private SmsMessage captureSingle() throws GatewayTimeoutException {
        ArgumentCaptor<SmsMessage> captor = ArgumentCaptor.forClass(SmsMessage.class);
        verify(gateway).submit(captor.capture());
        return captor.getValue();
    }

    private static Order order(String id, String name, String phone, int total) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-2"), name, new Email("test@test.ru"), phone))
                .items(List.of(new OrderItem("1", 1, new Money(total))))
                .delivery(new ExpressDelivery())
                .build(new OrderId(id));
    }

    @BeforeEach
    void setUp() {
        gateway = mock(SmsGatewayClient.class);
        notifier = new SmsNotifier(gateway);
        order = order("ORD-1", "Анна", "+79000000001", 299000);
    }

    @Test
    void уведомление_orderPlaced_имеет_корректный_текст() throws Exception {
        notifier.orderPlaced(order);

        SmsMessage msg = captureSingle();
        assertEquals("Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.", msg.body());
    }

    @Test
    void уведомление_orderPaid_имеет_корректный_текст() throws Exception {
        notifier.orderPaid(order);
        assertEquals("Заказ ORD-1 оплачен", captureSingle().body());
    }

    @Test
    void уведомление_orderShipped_имеет_корректный_текст() throws Exception {
        notifier.orderShipped(order);
        assertEquals("Заказ ORD-1 передан в доставку, срок 1 дн.",
                captureSingle().body());
    }

    @Test
    void уведомление_orderCancelled_имеет_корректный_текст() throws Exception {
        notifier.orderCancelled(order, Money.ZERO);
        assertEquals("Заказ ORD-1 отменён", captureSingle().body());
    }

    // ---------- номер ----------

    @Test
    void номер_телефона_с_плюсом_обрезается() throws Exception {
        notifier.orderPaid(order);
        assertEquals("79000000001", captureSingle().msisdn());
    }

    @Test
    void номер_телефона_без_плюса_обрезается() throws Exception {
        notifier.orderPaid(order("ORD-2", "Анна", "79000000001", 10000));
        assertEquals("79000000001", captureSingle().msisdn());
    }

    @Test
    void длинный_текст_обрезается() throws Exception {
        Order o = order("ORD-9", "А".repeat(200), "+79000000001", 349000);
        notifier.orderPlaced(o);

        String body = captureSingle().body();
        assertEquals(160, body.length());
        assertTrue(body.endsWith("..."));
    }

    @Test
    void текст_длиной_160_символов_не_обрезается() throws Exception {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        Order o = order("ORD-1", "А".repeat(160 - suffix.length()),
                "+79000000001", 349000);
        notifier.orderPlaced(o);

        String body = captureSingle().body();
        assertEquals(160, body.length());
        assertFalse(body.endsWith("..."));
    }

    @Test
    void текст_короче_160_символов_не_обрезается() throws Exception {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        Order o = order("ORD-1", "А".repeat(159 - suffix.length()),
                "+79000000001", 349000);
        notifier.orderPlaced(o);

        String body = captureSingle().body();
        assertEquals(159, body.length());
        assertFalse(body.endsWith("..."));
    }

    @Test
    void исключение_GatewayTimeoutException_подменяется_и_устанавливается_как_причина() throws Exception {
        GatewayTimeoutException timeout = new GatewayTimeoutException("timeout");
        doThrow(timeout).when(gateway).submit(any());

        NotificationFailedException ex = assertThrows(
                NotificationFailedException.class,
                () -> notifier.orderPaid(order));

        assertSame(timeout, ex.getCause());
    }

    @Test
    void исключения_других_типов_не_перехватываются() throws Exception {
        doThrow(new IllegalStateException("boom")).when(gateway).submit(any());
        assertThrows(IllegalStateException.class, () -> notifier.orderPaid(order));
    }
}
