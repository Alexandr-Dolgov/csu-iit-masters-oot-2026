package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderCancelledEventsTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void отмена_оплаченного_сначала_возврат_потом_клиент() {
        String out = capture(() -> {
            try (var context = new AnnotationConfigApplicationContext(
                    OrderFlowConfig.class, FixedDecemberTenth.class)) {
                Order order = place(context.getBean(PlaceOrder.class));
                context.getBean(PayOrder.class).pay(order.id(), order.total());
                context.getBean(CancelOrder.class).cancel(order.id());
            }
        });

        assertThat(out.replace("\r\n", "\n")).contains("""
                Возврат 650.00 руб. по заказу ORD-1, 10.12.2026
                [EMAIL anna@example.ru] Заказ ORD-1 отменён
                """);
    }

    @Test
    void отмена_нового_без_строки_возврата() {
        String out = capture(() -> {
            try (var context = new AnnotationConfigApplicationContext(
                    OrderFlowConfig.class, FixedDecemberTenth.class)) {
                Order order = place(context.getBean(PlaceOrder.class));
                context.getBean(CancelOrder.class).cancel(order.id());
            }
        });

        assertThat(out).doesNotContain("Возврат");
        assertThat(out).contains("[EMAIL anna@example.ru] Заказ ORD-1 отменён");
    }

    private Order place(PlaceOrder placeOrder) {
        return placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));
    }

    @Configuration
    static class FixedDecemberTenth {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"),
                    ZoneId.of("Asia/Yekaterinburg"));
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
}
