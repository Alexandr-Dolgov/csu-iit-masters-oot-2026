package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderFlowConfigTest {

    @Configuration
    static class TestClockConfig {

        @Bean
        @Primary
        public Clock fixedClock() {
            return Clock.fixed(
                    Instant.parse("2027-01-01T10:00:00Z"),
                    ZoneOffset.UTC
            );
        }
    }

    @Test
    void все_бины_доступны_в_контексте() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {

            assertThat(context.getBean(OrderRepository.class)).isNotNull();
            assertThat(context.getBean(Notifier.class)).isNotNull();
            assertThat(context.getBean(Clock.class)).isNotNull();
            assertThat(context.getBean(PlaceOrder.class)).isNotNull();
            assertThat(context.getBean(PayOrder.class)).isNotNull();
            assertThat(context.getBean(ShipOrder.class)).isNotNull();
            assertThat(context.getBean(CancelOrder.class)).isNotNull();
            assertThat(context.getBean(TextSalesReport.class)).isNotNull();
            assertThat(context.getBean(CsvSalesReport.class)).isNotNull();
        }
    }

    @Test
    void сценарии_и_отчёты_используют_общее_хранилище() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {

            Main.run(context);

            OrderRepository orders = context.getBean(OrderRepository.class);
            TextSalesReport text = context.getBean(TextSalesReport.class);
            CsvSalesReport csv = context.getBean(CsvSalesReport.class);

            assertThat(orders.findAll()).hasSize(4);
            assertThat(text.render()).contains("Заказов: 4");
            assertThat(csv.render()).contains("TOTAL;4;");
        }
    }

    @Test
    void фиксированные_часы_подменяют_системные() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);

            Customer customer = new Customer(
                    new CustomerId("c-1"),
                    "Анна",
                    new Email("anna@example.ru"),
                    "+79000000001"
            );

            Order.Builder draft = Order.builder()
                    .customer(customer)
                    .item("Чайник", 1, Money.rubles(2990))
                    .delivery(new Pickup())
                    .promo(Promo.NEWYEAR15);

            assertThatThrownBy(() -> placeOrder.place(draft))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("истёк");
        }
    }
}