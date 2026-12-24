package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class CancellationEventsTest {

    @Configuration
    static class FixedClockConfig {

        @Bean
        @Primary
        public Clock fixedClock() {
            return Clock.fixed(
                    Instant.parse("2026-12-10T05:00:00Z"),
                    ZoneId.of("Asia/Yekaterinburg")
            );
        }
    }

    private Order createOrder() {
        return Order.builder()
                .customer(new Customer(
                        new CustomerId("c-1"), "Анна",
                        new Email("anna@example.ru"),
                        "+79000000001"))
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    private String cancelAndCapture(boolean paid) {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedClockConfig.class)) {

            OrderRepository orders = context.getBean(OrderRepository.class);
            CancelOrder cancelOrder = context.getBean(CancelOrder.class);

            Order order = createOrder();

            if (paid) {
                order.pay();
            }

            orders.save(order);

            var buffer = new ByteArrayOutputStream();
            PrintStream original = System.out;

            try (var captured = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {

                System.setOut(captured);
                cancelOrder.cancel(order.id());

            } finally {
                System.setOut(original);
            }

            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    @Test
    void paidOrderRefundComesBeforeNotification() {

        String output = cancelAndCapture(true);

        String refund = "Возврат 350.00 руб. по заказу ORD-1, 10.12.2026";
        String notification = "Заказ ORD-1 отменён";

        assertThat(output).contains(refund, notification);
        assertThat(output.indexOf(refund)).isLessThan(output.indexOf(notification));
    }

    @Test
    void unpaidOrderHasNoRefund() {
        String output = cancelAndCapture(false);

        assertThat(output).doesNotContain("Возврат").contains("Заказ ORD-1 отменён");
    }
}