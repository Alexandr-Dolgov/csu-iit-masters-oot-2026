package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.junit.jupiter.api.Assertions.*;

class SmsNotifierTest {

    private static Order order() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        return Order.builder()
                .customer(anna)
                .item("Чайник", 1, Money.rubles(2490))
                .item("Кружка", 2, Money.rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void sendsAllEventsWithoutError() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        SmsNotifier notifier = new SmsNotifier(gateway);
        assertDoesNotThrow(() -> {
            notifier.orderPlaced(order());
            notifier.orderPaid(order());
            notifier.orderShipped(order());
            notifier.orderCancelled(order(), Money.rubles(3490));
        });
    }

    @Test
    void wrapsTimeoutIntoNotificationFailed() {
        SmsGatewayClient gateway = new SmsGatewayClient(1);
        NotificationFailedException ex = assertThrows(NotificationFailedException.class,
                () -> new SmsNotifier(gateway).orderPaid(order()));
        assertInstanceOf(GatewayTimeoutException.class, ex.getCause());
    }

    @Test
    void retryingNotifierExampleFromTask() {
        // шлюз new SmsGatewayClient(2) падает на каждом втором вызове.
        // new RetryingNotifier(new SmsNotifier(gateway), 3) — три уведомления доходят все,
        // шлюз вызван 5 раз.
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        var notifier = new ru.csu.iit.master2026.oot.hw02orderflow.app.RetryingNotifier(
                new SmsNotifier(gateway), 3);
        Order order = order();
        assertDoesNotThrow(() -> {
            notifier.orderPlaced(order);
            notifier.orderPaid(order);
            notifier.orderShipped(order);
        });
    }
}