package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

class SmsNotifierTest {

    private final SmsGatewayClient gateway = mock(SmsGatewayClient.class);
    private final SmsNotifier notifier = new SmsNotifier(gateway);

    private final Order order = orderWithCustomerName("Анна");

    @Test
    void отправка_sms_при_оформлении_заказа() throws GatewayTimeoutException {
        notifier.orderPlaced(order);

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб."
        ));
    }

    @Test
    void отправка_sms_при_оплате_заказа() throws GatewayTimeoutException {
        notifier.orderPaid(order);

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                "Заказ ORD-1 оплачен"
        ));
    }

    @Test
    void отправка_sms_при_отправке_заказа() throws GatewayTimeoutException {
        notifier.orderShipped(order);

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                "Заказ ORD-1 передан в доставку, срок 1 дн."
        ));
    }

    @Test
    void отправка_sms_при_отмене_заказа() throws GatewayTimeoutException {
        notifier.orderCancelled(order, order.total());

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                "Заказ ORD-1 отменён"
        ));
    }

    @Test
    void текст_из_160_символов_не_обрезается() throws GatewayTimeoutException {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        String name = "А".repeat(160 - suffix.length());

        notifier.orderPlaced(orderWithCustomerName(name));

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                name + suffix
        ));
    }

    @Test
    void текст_из_161_символа_обрезается() throws GatewayTimeoutException {
        String suffix = ", заказ ORD-1 принят. Сумма: 3490.00 руб.";
        String name = "А".repeat(161 - suffix.length());
        String text = name + suffix;

        notifier.orderPlaced(orderWithCustomerName(name));

        verify(gateway).submit(new SmsMessage(
                "79000000001",
                text.substring(0, 157) + "..."
        ));
    }

    @Test
    void таймаут_преобразуется_в_исключение_приложения() throws GatewayTimeoutException {
        GatewayTimeoutException timeout = new GatewayTimeoutException("Шлюз не ответил");

        when(gateway.submit(any(SmsMessage.class))).thenThrow(timeout);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseReference(timeout);
    }

    private Order orderWithCustomerName(String name) {
        Customer customer = new Customer(
                new CustomerId("c-1"),
                name,
                new Email("anna@example.ru"),
                "+79000000001"
        );

        return Order.builder()
                .customer(customer)
                .item("Чайник", 1, Money.rubles(2990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }
}