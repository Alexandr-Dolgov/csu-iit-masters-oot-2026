package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** Отмена в контейнере: сначала бухгалтерия, потом уведомление клиента. */
class OrderCancelledSpringTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Configuration
    @Import(OrderFlowConfig.class)
    static class OwnConfig {

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"),
                    ZoneId.of("Asia/Yekaterinburg"));
        }

        @Bean
        @Primary
        PrintingNotifier printingNotifier() {
            return new PrintingNotifier();
        }
    }

    static final class PrintingNotifier implements Notifier {

        final List<String> events = new ArrayList<>();

        @Override
        public void orderPlaced(Order order) {
            events.add("placed " + order.id());
        }

        @Override
        public void orderPaid(Order order) {
            events.add("paid " + order.id());
        }

        @Override
        public void orderShipped(Order order) {
            events.add("shipped " + order.id());
        }

        @Override
        public void orderCancelled(Order order, Money refund) {
            events.add("cancelled " + order.id() + " refund " + refund);
            System.out.println("NOTIFIED " + order.id() + " " + refund);
        }
    }

    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void отмена_сначала_печатает_возврат_потом_уведомляет_клиента() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(OrderFlowConfig.class, OwnConfig.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            CancelOrder cancelOrder = context.getBean(CancelOrder.class);
            PrintingNotifier notifier = (PrintingNotifier) context.getBean(Notifier.class);

            Order order = placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Чайник", 1, rubles(2490))
                    .item("Кружка", 2, rubles(350))
                    .delivery(new CourierDelivery()));
            payOrder.pay(order.id(), order.total());

            String output = capture(() -> cancelOrder.cancel(order.id()));

            assertThat(output.lines().toList()).containsExactly(
                    "Возврат " + order.total() + " по заказу ORD-1, 10.12.2026",
                    "NOTIFIED ORD-1 " + order.total());
            assertThat(notifier.events).containsExactly(
                    "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund " + order.total());
        }
    }
}
