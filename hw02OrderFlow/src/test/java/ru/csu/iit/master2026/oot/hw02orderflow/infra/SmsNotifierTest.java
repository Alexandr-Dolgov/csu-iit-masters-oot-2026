package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class SmsNotifierTest {

    private Order order(String name) {
        return Order.builder()
                .customer(new Customer(
                        new CustomerId("c-1"),
                        name,
                        new Email("anna@example.ru"),
                        "+79000000001"))
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void sendsAllEvents() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        SmsNotifier notifier = new SmsNotifier(gateway);
        Order order = order("Анна");

        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);
        notifier.orderCancelled(order, Money.ZERO);

        ArgumentCaptor<SmsMessage> captor =
                ArgumentCaptor.forClass(SmsMessage.class);

        verify(gateway, times(4)).submit(captor.capture());

        assertThat(captor.getAllValues()).containsExactly(
                new SmsMessage("79000000001",
                        "Анна, заказ ORD-1 принят. Сумма: 350.00 руб."),
                new SmsMessage("79000000001",
                        "Заказ ORD-1 оплачен"),
                new SmsMessage("79000000001",
                        "Заказ ORD-1 передан в доставку, срок "
                                + order.delivery().days() + " дн."),
                new SmsMessage("79000000001",
                        "Заказ ORD-1 отменён")
        );
    }

    @Test
    void convertsGatewayTimeout() {
        SmsNotifier notifier =
                new SmsNotifier(new SmsGatewayClient(1));

        assertThatThrownBy(() -> notifier.orderPaid(order("Анна")))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void truncatesLongMessage() throws Exception {
        SmsGatewayClient gateway = mock(SmsGatewayClient.class);
        SmsNotifier notifier = new SmsNotifier(gateway);

        notifier.orderPlaced(order("А".repeat(200)));

        ArgumentCaptor<SmsMessage> captor =
                ArgumentCaptor.forClass(SmsMessage.class);

        verify(gateway).submit(captor.capture());

        String body = captor.getValue().body();

        assertThat(body).hasSize(160).endsWith("...");
        assertThat(body).isEqualTo("А".repeat(157) + "...");
    }
}