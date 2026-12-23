package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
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

/** Шлюз final и печатает в консоль — что именно в него ушло, видно по выводу. */
class SmsNotifierTest {

    private static final String PREFIX = "[SMS-GW 79000000001] ";

    private final PrintStream original = System.out;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

    @BeforeEach
    void capture() {
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restore() {
        System.setOut(original);
    }

    @Test
    void четыре_события_четыре_текста_номер_без_плюса() {
        Order order = order("Анна");

        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);
        notifier.orderCancelled(order, Money.ZERO);

        assertThat(sent()).containsExactly(
                PREFIX + "Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                PREFIX + "Заказ ORD-1 оплачен",
                PREFIX + "Заказ ORD-1 передан в доставку, срок 1 дн.",
                PREFIX + "Заказ ORD-1 отменён");
    }

    @Test
    void текст_ровно_160_не_обрезается() {
        int tail = ", заказ ORD-1 принят. Сумма: 3490.00 руб.".length();

        notifier.orderPlaced(order("я".repeat(160 - tail)));

        String text = sent().getFirst().substring(PREFIX.length());
        assertThat(text).hasSize(160).endsWith("3490.00 руб.");
    }

    @Test
    void текст_161_обрезается_до_157_и_многоточия() {
        int tail = ", заказ ORD-1 принят. Сумма: 3490.00 руб.".length();
        String name = "я".repeat(161 - tail);
        String full = name + ", заказ ORD-1 принят. Сумма: 3490.00 руб.";

        notifier.orderPlaced(order(name));

        String text = sent().getFirst().substring(PREFIX.length());
        assertThat(text).hasSize(160).isEqualTo(full.substring(0, 157) + "...");
    }

    @Test
    void таймаут_шлюза_переведён_на_язык_порта() {
        SmsNotifier broken = new SmsNotifier(new SmsGatewayClient(1));

        assertThatThrownBy(() -> broken.orderPaid(order("Анна")))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    private List<String> sent() {
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static Order order(String name) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), name, new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(2990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }
}
