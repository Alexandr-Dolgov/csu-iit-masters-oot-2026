package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.LoyaltyPoints;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.MessageTemplates;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RuTemplates;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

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

    @Configuration
    static class WithPaidListener {

        static final class PaidRecorder {

            private final List<OrderPaid> paid = new ArrayList<>();

            @EventListener
            public void onOrderPaid(OrderPaid event) {
                paid.add(event);
            }
        }

        @Bean
        PaidRecorder paidRecorder() {
            return new PaidRecorder();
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
    void контекст_подключает_русскую_фабрику_текстов() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            assertThat(context.getBean(MessageTemplates.class)).isInstanceOf(RuTemplates.class);

            Order order = Order.builder()
                    .customer(new Customer(new CustomerId("c-1"), "Анна",
                            new Email("anna@example.ru"), "+79000000001"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup())
                    .build(new OrderId("ORD-1"));
            Notifier notifier = context.getBean(Notifier.class);

            assertThat(output(() -> notifier.orderPlaced(order)))
                    .isEqualTo("[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 350.00 руб.");
        }
    }

    @Test
    void отправка_через_контекст_начисляет_баллы_LoyaltyPoints() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            ShipOrder shipOrder = context.getBean(ShipOrder.class);
            LoyaltyPoints points = context.getBean(LoyaltyPoints.class);
            CustomerId customer = new CustomerId("c-1");

            Order order = placeOrder.place(Order.builder()
                    .customer(new Customer(customer, "Анна",
                            new Email("anna@example.ru"), "+79000000001"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));

            payOrder.pay(order.id(), rubles(350));
            assertThat(points.balance(customer)).isEqualTo(Money.ZERO);

            assertThat(output(() -> shipOrder.ship(order.id())))
                    .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 0 дн.");

            assertThat(points.balance(customer)).isEqualTo(new Money(350));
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

    @Test
    void новый_подписчик_получает_OrderPaid_через_новый_бин() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockConfig.class, WithPaidListener.class)) {

            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);

            Order order = placeOrder.place(Order.builder()
                    .customer(new Customer(new CustomerId("c-1"), "Анна",
                            new Email("anna@example.ru"), "+79000000001"))
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));

            assertThat(context.getBean(WithPaidListener.PaidRecorder.class).paid).isEmpty();

            payOrder.pay(order.id(), rubles(350));

            assertThat(context.getBean(WithPaidListener.PaidRecorder.class).paid)
                    .extracting(OrderPaid::order)
                    .containsExactly(order);
        }
    }

    private static String output(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).strip();
    }
}
