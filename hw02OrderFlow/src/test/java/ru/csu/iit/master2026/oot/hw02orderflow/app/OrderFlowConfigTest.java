package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class OrderFlowConfigTest {

    @Test
    void placeOrderSavesToSharedRepository() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            OrderRepository orders = context.getBean(OrderRepository.class);

            Order order = placeOrder.place(
                    Order.builder()
                            .customer(new Customer(
                                    new CustomerId("c-1"),
                                    "Анна",
                                    new Email("anna@example.ru"),
                                    "+79000000001"
                            ))
                            .item("Кружка", 1, Money.rubles(350))
                            .delivery(new Pickup()));

            assertThat(orders.find(order.id())).contains(order);
            assertThat(context.getBean(OrderRepository.class)).isSameAs(orders);
        }
    }

    @Configuration
    static class TestClockConfig {

        @Bean
        @Primary
        public Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-10T05:00:00Z"), ZoneId.of("Asia/Yekaterinburg"));
        }
    }

    @Test
    void supportsPrimaryClock() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {

            Clock clock = context.getBean(Clock.class);

            assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
            assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Yekaterinburg"));
        }
    }
}