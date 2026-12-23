package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.LoyaltyPoints;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

public class OrderFlowConfigTest {

    @Configuration
    static class FixedClockConfig {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(
                    Instant.parse("2026-12-10T05:00:00Z"),
                    ZoneOffset.ofHours(5)
            );
        }
    }

    @Configuration
    static class RecordingNotifierConfig{
        @Bean
        @Primary
        RecordingNotifier recordingNotifier(){
            return new RecordingNotifier();
        }
    }

    @Test
    void отгрузкаПубликуетСобытиеИВызываетПодписчиков() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(
                    OrderFlowConfig.class,
                    FixedClockConfig.class,
                    RecordingNotifierConfig.class
            );
            context.refresh();

            Customer customer = new Customer(
                    new CustomerId("c-1"),
                    "Анна",
                    new Email("anna@example.ru"),
                    "+79000000001"
            );

            Order order = context.getBean(PlaceOrder.class).place(
                    Order.builder()
                            .customer(customer)
                            .item("Товар", 1, Money.rubles(1000))
                            .delivery(new CourierDelivery())
            );

            context.getBean(PayOrder.class).pay(order.id(), order.total());
            context.getBean(ShipOrder.class).ship(order.id());

            RecordingNotifier notifier =
                    context.getBean(RecordingNotifier.class);

            assertThat(notifier.events).containsExactly(
                    "placed " + order.id(),
                    "paid " + order.id(),
                    "shipped " + order.id()
            );

            assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);

            assertThat(context.getBean(LoyaltyPoints.class).balance(customer.id()))
                    .isEqualTo(order.total().percent(1));
        }
    }

    @Test
    void primaryClockReplacesDefaultClock() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(OrderFlowConfig.class, FixedClockConfig.class);
            context.refresh();

            Clock clock = context.getBean(Clock.class);

            assertThat(clock.instant())
                    .isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
            assertThat(clock.getZone())
                    .isEqualTo(ZoneOffset.ofHours(5));
        }
    }

    @Test
    void создает_все_необходимые_бины() {
        try (var context =
                     new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {

            assertThat(context.getBean(PlaceOrder.class)).isNotNull();
            assertThat(context.getBean(PayOrder.class)).isNotNull();
            assertThat(context.getBean(ShipOrder.class)).isNotNull();
            assertThat(context.getBean(CancelOrder.class)).isNotNull();

            assertThat(context.getBean(TextSalesReport.class)).isNotNull();
            assertThat(context.getBean(CsvSalesReport.class)).isNotNull();

            assertThat(context.getBean(Clock.class)).isNotNull();
        }
    }

    @Test
    void сценарий_и_отчеты_используют_один_репозиторий() {
        try (var context =
                     new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            TextSalesReport report = context.getBean(TextSalesReport.class);

            Customer customer = new Customer(
                    new CustomerId("c-1"),
                    "Анна",
                    new Email("anna@example.ru"),
                    "+79000000001"
            );

            Order order = placeOrder.place(
                    Order.builder()
                            .customer(customer)
                            .item("Товар", 1, Money.rubles(100))
                            .delivery(new ExpressDelivery())
            );

            assertThat(report.render()).contains(order.id().toString());
        }
    }

    @Test
    void отчеты_получаются_по_конкретному_типу() {
        try (var context =
                     new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {

            assertThatCode(() -> context.getBean(TextSalesReport.class))
                    .doesNotThrowAnyException();

            assertThatCode(() -> context.getBean(CsvSalesReport.class))
                    .doesNotThrowAnyException();

            assertThatThrownBy(() -> context.getBean(SalesReport.class))
                    .isInstanceOf(org.springframework.beans.factory.NoUniqueBeanDefinitionException.class);
        }
    }
}
