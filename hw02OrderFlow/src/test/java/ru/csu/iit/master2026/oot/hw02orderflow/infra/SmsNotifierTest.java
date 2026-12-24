package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.RetryingNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

    private Order sampleOrder(String name) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), name,
                        new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, rubles(2490))
                .item("Кружка", 2, rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    private Order expressOrder() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна",
                        new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, rubles(2490))
                .item("Кружка", 2, rubles(350))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }

    private static List<String> captureLines(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        String text = buffer.toString(StandardCharsets.UTF_8).strip();
        return text.isEmpty() ? List.of() : text.lines().toList();
    }

    @Test
    void отправляет_все_четыре_события_в_правильном_формате_и_без_плюса() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        Notifier notifier = new SmsNotifier(gateway);
        Order order = expressOrder();

        List<String> lines = captureLines(() -> {
            notifier.orderPlaced(order);
            notifier.orderPaid(order);
            notifier.orderShipped(order);
            notifier.orderCancelled(order, Money.ZERO);
        });

        assertThat(lines).containsExactly(
                "[SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 3690.00 руб.",
                "[SMS-GW 79000000001] Заказ ORD-1 оплачен",
                "[SMS-GW 79000000001] Заказ ORD-1 передан в доставку, срок 1 дн.",
                "[SMS-GW 79000000001] Заказ ORD-1 отменён"
        );
    }

    @Test
    void обрезает_текст_длиннее_160_символов_с_многоточием() {
        SmsGatewayClient gateway = new SmsGatewayClient(0);
        Notifier notifier = new SmsNotifier(gateway);
        Order order = sampleOrder("А".repeat(200));

        List<String> lines = captureLines(() -> notifier.orderPlaced(order));

        assertThat(lines).hasSize(1);
        String prefix = "[SMS-GW 79000000001] ";
        String body = lines.get(0).substring(prefix.length());
        assertThat(body).hasSize(160).endsWith("...");
    }

    @Test
    void заворачивает_GatewayTimeoutException_в_NotificationFailedException_с_причиной() {
        SmsGatewayClient gateway = new SmsGatewayClient(1);
        Notifier notifier = new SmsNotifier(gateway);

        assertThatThrownBy(() -> notifier.orderPaid(sampleOrder("Анна")))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void повтор_поверх_адаптера_доводит_три_уведомления_за_пять_вызовов_шлюза() {
        SmsGatewayClient gateway = new SmsGatewayClient(2);
        Notifier notifier = new RetryingNotifier(new SmsNotifier(gateway), 3);
        Order order = sampleOrder("Анна");

        List<String> lines = captureLines(() -> {
            notifier.orderPlaced(order);
            notifier.orderPaid(order);
            notifier.orderCancelled(order, Money.ZERO);
        });

        assertThat(lines).hasSize(3);
        // SmsGatewayClient(2) падает на каждом 2-м вызове: вызовы 2 и 4 упали, 1, 3 и 5 дошли.
        // Значит, следующий вызов — 6-й (чётный), и он должен упасть.
        assertThatThrownBy(() -> new SmsNotifier(gateway).orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }
}
