package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.config.TestConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** Бухгалтерия из контекста подписана только на отмену: печатает возврат с датой по часам. */
class AccountingTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private AnnotationConfigApplicationContext context;
    private Accounting accounting;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        accounting = context.getBean(Accounting.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    private Order order(String id) {
        return Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId(id));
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
    void при_ненулевом_возврате_печатает_строку_с_датой() {
        OrderCancelled event = new OrderCancelled(order("ORD-1"), rubles(3490));

        String output = capture(() -> accounting.onOrderCancelled(event));

        assertThat(output.lines().toList())
                .containsExactly("Возврат 3490.00 руб. по заказу ORD-1, 22.12.2026");
    }

    @Test
    void при_нулевом_возврате_ничего_не_печатает() {
        OrderCancelled event = new OrderCancelled(order("ORD-1"), Money.ZERO);

        assertThat(capture(() -> accounting.onOrderCancelled(event))).isEmpty();
    }

    @Test
    void дата_берётся_в_зоне_часов() {
        try (AnnotationConfigApplicationContext zoneContext = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, ZoneConfig.class)) {
            Accounting late = zoneContext.getBean(Accounting.class);
            OrderCancelled event = new OrderCancelled(order("ORD-1"), rubles(3490));

            String output = capture(() -> late.onOrderCancelled(event));

            assertThat(output.lines().toList())
                    .containsExactly("Возврат 3490.00 руб. по заказу ORD-1, 10.12.2026");
        }
    }

    @Configuration
    @Import(OrderFlowConfig.class)
    static class ZoneConfig {

        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-09T20:00:00Z"),
                    ZoneId.of("Asia/Yekaterinburg"));
        }
    }
}
