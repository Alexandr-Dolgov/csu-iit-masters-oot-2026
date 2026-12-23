package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderFlowConfigTest {

    static class TestClockConfig {
        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Test
    void сценарии_и_отчёты_работают_с_одним_хранилищем() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {
            Main.run(context);

            OrderRepository orders = context.getBean(OrderRepository.class);
            assertThat(orders.findAll()).hasSize(4);
            assertThat(context.getBean(TextSalesReport.class).render()).contains("Заказов: 4");
            assertThat(context.getBean(CsvSalesReport.class).render()).contains("ORD-1;SHIPPED;349000");

            OrderId id = new OrderId("ORD-4");
            context.getBean(CancelOrder.class).cancel(id);
            assertThat(orders.find(id).orElseThrow().status()).isEqualTo(OrderStatus.CANCELLED);
        }
    }

    @Test
    void оба_отчёта_используют_общий_кеш() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {
            TextSalesReport text = context.getBean(TextSalesReport.class);
            CsvSalesReport csv = context.getBean(CsvSalesReport.class);
            assertThat(text.render()).contains("Заказов: 0");

            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            context.getBean(PlaceOrder.class).place(Order.builder().customer(anna)
                    .item("Чайник", 1, rubles(2490)).delivery(new CourierDelivery()));

            assertThat(csv.render()).contains("TOTAL;0;0");
            context.getBean(CachingOrderHistory.class).invalidate();
            assertThat(csv.render()).contains("ORD-1;NEW;279000");
            assertThat(text.render()).contains("Заказов: 1");
        }
    }

    @Test
    void после_нового_года_промокод_не_действует() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestClockConfig.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            Order.Builder draft = Order.builder()
                    .customer(anna)
                    .item("Чайник", 1, rubles(2490))
                    .delivery(new CourierDelivery())
                    .promo(Promo.NEWYEAR15);

            assertThatThrownBy(() -> placeOrder.place(draft))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("NEWYEAR15");
        }
    }
}
