package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsMessage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

public class SmsNotifierMockitoTest {
    private final SmsGatewayClient smsGatewayClient = mock(SmsGatewayClient.class);
    private final SmsNotifier smsNotifier = new SmsNotifier(smsGatewayClient);
    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final Order order = Order.builder()
            .customer(anna)
            .item("Чайник", 1, rubles(2490))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    @Test
    void уведомление_об_оплате() throws GatewayTimeoutException {
        smsNotifier.orderPaid(order);
        verify(smsGatewayClient).submit(
                new SmsMessage("79000000001", "Заказ ORD-1 оплачен")
        );
    }

    @Test
    void длинное_сообщение_сокращается() throws GatewayTimeoutException {
        String name = "А".repeat(200);
        Customer a = new Customer(new CustomerId("c-1"), name,
                new Email("anna@example.ru"), "+79000000001");
        Order order = Order.builder()
                .customer(a)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
        smsNotifier.orderPlaced(order);
        verify(smsGatewayClient).submit(
                new SmsMessage("79000000001", "А".repeat(157) + "...")
        );
    }

    @Test
    void таймаут_шлюза_преобразуется_в_ошибку_уведомления() throws GatewayTimeoutException {
        doThrow(GatewayTimeoutException.class)
                .when(smsGatewayClient)
                .submit(any(SmsMessage.class));
        assertThatThrownBy(() -> smsNotifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);;
    }
}
