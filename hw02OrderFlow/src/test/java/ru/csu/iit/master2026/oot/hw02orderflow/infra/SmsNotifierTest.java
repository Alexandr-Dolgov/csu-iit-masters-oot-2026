package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.RetryingNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.DeliveryTariff;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SmsNotifierTest {

    private static Order order(String name, String phone) {
        return order(name, phone, new Pickup());
    }

    private static Order order(String name, String phone, DeliveryTariff delivery) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), name,
                        new Email("anna@example.ru"), phone))
                .item("Чайник", 1, rubles(2490))
                .item("Кружка", 2, rubles(350))
                .delivery(delivery)
                .build(new OrderId("ORD-1"));
    }

    private static String output(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).strip();
    }

    @Test
    void orderPlaced_отправляет_текст_и_убирает_плюс_из_номера() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        String out = output(() -> notifier.orderPlaced(order("Анна", "+79000000001")));

        assertThat(out).isEqualTo(
                "[SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 3190.00 руб.");
    }

    @Test
    void orderPlaced_не_меняет_номер_без_плюса() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        String out = output(() -> notifier.orderPlaced(order("Анна", "79000000001")));

        assertThat(out).isEqualTo(
                "[SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 3190.00 руб.");
    }

    @Test
    void orderPaid_отправляет_текст_оплаты() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        String out = output(() -> notifier.orderPaid(order("Анна", "+79000000001")));

        assertThat(out).isEqualTo("[SMS-GW 79000000001] Заказ ORD-1 оплачен");
    }

    @Test
    void orderShipped_отправляет_срок_доставки() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        String out = output(() -> notifier.orderShipped(
                order("Анна", "+79000000001", new ExpressDelivery())));

        assertThat(out).isEqualTo(
                "[SMS-GW 79000000001] Заказ ORD-1 передан в доставку, срок 1 дн.");
    }

    @Test
    void orderCancelled_отправляет_текст_отмены() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        String out = output(() -> notifier.orderCancelled(
                order("Анна", "+79000000001"), rubles(3190)));

        assertThat(out).isEqualTo("[SMS-GW 79000000001] Заказ ORD-1 отменён");
    }

    @Test
    void текст_длиной_ровно_160_символов_не_обрезается() {
        String suffix = ", заказ ORD-1 принят. Сумма: 3190.00 руб.";
        String name = "А".repeat(160 - suffix.length());
        String full = name + suffix;
        assertThat(full).hasSize(160);

        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));
        String out = output(() -> notifier.orderPlaced(order(name, "+79000000001")));

        assertThat(out).isEqualTo("[SMS-GW 79000000001] " + full);
    }

    @Test
    void длинный_текст_обрезается_до_157_символов_и_многоточия() {
        String suffix = ", заказ ORD-1 принят. Сумма: 3190.00 руб.";
        String full = "А".repeat(200) + suffix;
        String expectedBody = full.substring(0, 157) + "...";

        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));
        String out = output(() -> notifier.orderPlaced(order("А".repeat(200), "+79000000001")));
        String body = out.substring(out.indexOf("] ") + 2);

        assertThat(body)
                .hasSize(160)
                .endsWith("...")
                .isEqualTo(expectedBody);
    }

    @Test
    void таймаут_шлюза_превращается_в_NotificationFailedException_с_причиной() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(1));

        assertThatThrownBy(() -> notifier.orderPaid(order("Анна", "+79000000001")))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void ошибка_данных_не_заворачивается_в_NotificationFailedException() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));

        assertThatThrownBy(() -> notifier.orderPlaced(order("Анна", "+7900")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void три_уведомления_через_повтор_дают_пять_вызовов_шлюза() {
        Notifier notifier = new RetryingNotifier(
                new SmsNotifier(new SmsGatewayClient(2)), 3);

        String out = output(() -> {
            notifier.orderPlaced(order("Анна", "+79000000001"));
            notifier.orderPaid(order("Анна", "+79000000001"));
            notifier.orderShipped(order("Анна", "+79000000001", new ExpressDelivery()));
        });

        assertThat(out.lines()).containsExactly(
                "[SMS-GW 79000000001] Анна, заказ ORD-1 принят. Сумма: 3190.00 руб.",
                "[SMS-GW 79000000001] Заказ ORD-1 оплачен",
                "[SMS-GW 79000000001] Заказ ORD-1 передан в доставку, срок 1 дн."
        );
    }
}