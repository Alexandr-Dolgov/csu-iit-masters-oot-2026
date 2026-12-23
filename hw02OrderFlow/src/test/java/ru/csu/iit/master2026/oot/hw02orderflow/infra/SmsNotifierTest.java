package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.NotificationFailedException;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.GatewayTimeoutException;
import ru.csu.iit.master2026.oot.hw02orderflow.vendor.sms.SmsGatewayClient;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmsNotifierTest {

    private Order order(String name, String phone) {
        Customer customer = new Customer(
                new CustomerId("c-1"),
                name,
                new Email("anna@example.ru"),
                phone
        );

        return Order.builder()
                .customer(customer)
                .item("Товар", 1, Money.rubles(2990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void отправляет_sms_на_номер_без_плюса() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;

        try {
            System.setOut(new PrintStream(output));

            notifier.orderPaid(order("Анна", "+79000000001"));

            assertThat(output.toString())
                    .contains("[SMS-GW 79000000001] Заказ ORD-1 оплачен");
        } finally {
            System.setOut(original);
        }
    }

    @Test
    void оборачивает_таймаут_шлюза() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(1));

        assertThatThrownBy(() ->
                notifier.orderPaid(order("Анна", "+79000000001")))
                .isInstanceOf(NotificationFailedException.class)
                .hasCauseInstanceOf(GatewayTimeoutException.class);
    }

    @Test
    void обрезает_длинное_сообщение_до_160_символов() {
        SmsNotifier notifier = new SmsNotifier(new SmsGatewayClient(0));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream original = System.out;

        try {
            System.setOut(new PrintStream(output));

            notifier.orderPlaced(order("А".repeat(200), "+79000000001"));

            String message = output.toString().strip();
            String body = message.substring(message.indexOf("] ") + 2);

            assertThat(body).hasSize(160);
            assertThat(body).endsWith("...");
        } finally {
            System.setOut(original);
        }
    }
}
