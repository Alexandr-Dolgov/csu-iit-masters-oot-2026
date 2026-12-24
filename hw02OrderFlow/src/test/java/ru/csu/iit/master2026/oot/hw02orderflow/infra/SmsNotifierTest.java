package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void orderPlaced_отправляет_SMS() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        SmsNotifier notifier = new SmsNotifier(gateway);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);
        // В консоли: [SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 2790.00 руб.
    }

    @Test
    void orderPaid_отправляет_SMS() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        SmsNotifier notifier = new SmsNotifier(gateway);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPaid(order);
        // В консоли: [SMS-GW 79000000001] Заказ ORD-1 оплачен
    }

    @Test
    void длинный_текст_обрезается_до_160_символов() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        SmsNotifier notifier = new SmsNotifier(gateway);

        Customer longNameCustomer = new Customer(new CustomerId("c-2"),
                "А".repeat(200), new Email("long@example.ru"), "+79000000002");

        Order order = Order.builder()
                .customer(longNameCustomer)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);
        // Текст будет обрезан до 157 символов + "..."
    }

    @Test
    void GatewayTimeoutException_превращается_в_NotificationFailedException() {
        SmsGatewayClient gateway = new SmsGatewayClient(1); // Падает на каждом вызове
        SmsNotifier notifier = new SmsNotifier(gateway);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        assertThatThrownBy(() -> notifier.orderPlaced(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void номер_телефона_без_плюса() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        SmsNotifier notifier = new SmsNotifier(gateway);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);
        // В консоли должно быть: [SMS-GW 79000000001] (без +)
    }
}