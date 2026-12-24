package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.SmsNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class RetryingNotifierTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void maxAttempts_меньше_1_выбрасывает_IllegalArgumentException() {
        Notifier inner = new Notifier() {
            public void orderPlaced(Order order) {}
            public void orderPaid(Order order) {}
            public void orderShipped(Order order) {}
            public void orderCancelled(Order order, Money refund) {}
        };
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void повтор_при_NotificationFailedException() {
        // Шлюз падает на каждом 2-м вызове
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        SmsNotifier smsNotifier = new SmsNotifier(gateway);
        RetryingNotifier retrying = new RetryingNotifier(smsNotifier, 3);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        // 3 уведомления подряд доходят все, шлюз вызван 5 раз
        retrying.orderPlaced(order);
        retrying.orderPlaced(order);
        retrying.orderPlaced(order);
    }

    @Test
    void последняя_неудача_пробрасывает_исключение() {
        // Шлюз падает всегда
        SmsGatewayClient gateway = new SmsGatewayClient(1);
        SmsNotifier smsNotifier = new SmsNotifier(gateway);
        RetryingNotifier retrying = new RetryingNotifier(smsNotifier, 3);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        assertThatThrownBy(() -> retrying.orderPlaced(order))
                .isInstanceOf(NotificationFailedException.class);
    }

    @Test
    void другие_исключения_пробрасываются_сразу() {
        Notifier failingNotifier = new Notifier() {
            public void orderPlaced(Order order) { throw new RuntimeException("Другая ошибка"); }
            public void orderPaid(Order order) {}
            public void orderShipped(Order order) {}
            public void orderCancelled(Order order, Money refund) {}
        };
        RetryingNotifier retrying = new RetryingNotifier(failingNotifier, 3);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        assertThatThrownBy(() -> retrying.orderPlaced(order))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Другая ошибка");
    }
}