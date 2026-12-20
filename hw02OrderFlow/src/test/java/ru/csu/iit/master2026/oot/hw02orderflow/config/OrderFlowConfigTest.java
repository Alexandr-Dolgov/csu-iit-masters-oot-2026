package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderFlowConfigTest {

    @Configuration
    static class FixedClockConfig {

        @Primary
        @Bean
        Clock fixedClock() {
            return Clock.fixed(
                    Instant.parse("2027-01-01T05:00:00Z"),
                    ZoneId.of("Asia/Yekaterinburg"));
        }
    }

    @Test
    void контекст_создаёт_сценарии_отчёты_и_общее_хранилище() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            ShipOrder shipOrder = context.getBean(ShipOrder.class);
            OrderRepository orders = context.getBean(OrderRepository.class);

            Order order = placeOrder.place(Order.builder()
                    .customer(new Customer(new CustomerId("c-1"), "Анна",
                            new Email("anna@example.ru"), "+79000000001"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));

            payOrder.pay(order.id(), rubles(350));
            shipOrder.ship(order.id());

            assertThat(orders.find(order.id())).contains(order);
            assertThat(context.getBean(TextSalesReport.class).render())
                    .contains("ORD-1", "SHIPPED");
            assertThat(context.getBean(CsvSalesReport.class).render())
                    .contains("ORD-1;SHIPPED;");

            Order cancelled = placeOrder.place(Order.builder()
                    .customer(new Customer(new CustomerId("c-2"), "Борис",
                            new Email("boris@example.ru"), "+79000000002"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));
            context.getBean(CancelOrder.class).cancel(cancelled.id());

            assertThat(orders.find(cancelled.id()).orElseThrow().status())
                    .isEqualTo(OrderStatus.CANCELLED);
        }
    }

    @Test
    void getBean_по_общему_типу_SalesReport_неоднозначен() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            assertThatThrownBy(() -> context.getBean(SalesReport.class))
                    .isInstanceOf(NoUniqueBeanDefinitionException.class);
        }
    }

    @Test
    void primary_бин_часов_подменяет_часы_конфигурации() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            Clock clock = context.getBean(Clock.class);

            assertThat(clock.instant()).isEqualTo(Instant.parse("2027-01-01T05:00:00Z"));
            assertThat(clock.getZone()).isEqualTo(ZoneId.of("Asia/Yekaterinburg"));
        }
    }

    @Test
    void часы_из_контекста_доходят_до_PlaceOrder() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);

            assertThatThrownBy(() -> placeOrder.place(Order.builder()
                    .customer(new Customer(new CustomerId("c-1"), "Анна",
                            new Email("anna@example.ru"), "+79000000001"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup())
                    .promo(Promo.NEWYEAR15)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("NEWYEAR15");
        }
    }
}
