package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RetryingNotifierTest {

    private static final Order ORDER = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("test@test.ru"), "+79000000001"))
            .item("1", 1, new Money(349000))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    private Notifier inner;

    @BeforeEach
    void setUp() {
        inner = mock(Notifier.class);   // по умолчанию все методы — no-op
    }

    @Test
    void нельзя_указать_максимально_0_попыток() {
        assertThrows(IllegalArgumentException.class,
                () -> new RetryingNotifier(inner, 0));
    }

    @Test
    void нельзя_указать_негативное_количество_попыток() {
        assertThrows(IllegalArgumentException.class,
                () -> new RetryingNotifier(inner, -3));
    }

    @Test
    void счастливый_сценарий() {
        new RetryingNotifier(inner, 3).orderPlaced(ORDER);

        verify(inner, times(1)).orderPlaced(ORDER);
        verifyNoMoreInteractions(inner);
    }

    @Test
    void повторные_попытки_прекращаются_после_успешной_отправки() {
        doThrow(new NotificationFailedException("fail-1"))
                .doThrow(new NotificationFailedException("fail-2"))
                .doNothing()
                .when(inner).orderPlaced(any());

        new RetryingNotifier(inner, 3).orderPlaced(ORDER);

        verify(inner, times(3)).orderPlaced(ORDER);
    }

    @Test
    void количество_повторных_попыток_не_превышает_заданное() {
        doThrow(new NotificationFailedException("always"))
                .when(inner).orderPlaced(any());

        assertThrows(NotificationFailedException.class,
                () -> new RetryingNotifier(inner, 3).orderPlaced(ORDER));

        verify(inner, times(3)).orderPlaced(ORDER);
    }

    @Test
    void другие_исключения_не_вызывают_повторной_отправки() {
        doThrow(new IllegalStateException("boom"))
                .when(inner).orderPlaced(any());

        assertThrows(IllegalStateException.class,
                () -> new RetryingNotifier(inner, 5).orderPlaced(ORDER));

        verify(inner, times(1)).orderPlaced(ORDER);
    }

    @Test
    void проверка_сценария_из_задания() throws GatewayTimeoutException {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        List<SmsMessage> delivered = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        doAnswer(invocation -> {
            SmsMessage msg = invocation.getArgument(0);
            if (calls.incrementAndGet() % 2 == 0) {
                throw new GatewayTimeoutException("timeout");
            }
            delivered.add(msg);
            return null;
        }).when(gateway).submit(any());
        RetryingNotifier notifier =
                new RetryingNotifier(new SmsNotifier(gateway), 3);

        notifier.orderPlaced(ORDER);
        notifier.orderPaid(ORDER);
        notifier.orderShipped(ORDER);

        verify(gateway, times(5)).submit(any());
        assertEquals(3, delivered.size());
    }
}