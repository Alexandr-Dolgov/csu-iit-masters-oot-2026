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
import ru.csu.iit.master2026.oot.hw02orderflow.app.Main;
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
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;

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

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");

    @Configuration
    static class FixedClockDec10Config {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), CHELYABINSK);
        }
    }

    @Configuration
    static class FixedClockJan1Config {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2027-01-01T00:00:00+05:00"), CHELYABINSK);
        }
    }

    @Test
    void все_бины_доступны_по_классу_и_хранилище_одно_на_всех() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedClockDec10Config.class)) {
            OrderRepository repo = context.getBean(OrderRepository.class);
            Notifier notifier = context.getBean(Notifier.class);
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            ShipOrder shipOrder = context.getBean(ShipOrder.class);
            CancelOrder cancelOrder = context.getBean(CancelOrder.class);
            TextSalesReport textReport = context.getBean(TextSalesReport.class);
            CsvSalesReport csvReport = context.getBean(CsvSalesReport.class);

            assertThat(context.getBean(OrderRepository.class)).isSameAs(repo);
            assertThat(context.getBean(Notifier.class)).isSameAs(notifier);
            assertThat(payOrder).isNotNull();
            assertThat(shipOrder).isNotNull();
            assertThat(cancelOrder).isNotNull();

            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            Order placed = placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));

            assertThat(repo.find(placed.id())).contains(placed);
            assertThat(textReport.render()).contains("ORD-1");
            assertThat(csvReport.render()).contains("ORD-1;NEW;35000");
        }
    }

    @Test
    void getBean_по_общему_типу_SalesReport_падает_из_за_неоднозначности() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            assertThatThrownBy(() -> context.getBean(SalesReport.class))
                    .isInstanceOf(NoUniqueBeanDefinitionException.class);
        }
    }

    @Test
    void подмена_часов_через_Primary_влияет_на_PlaceOrder() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedClockJan1Config.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");

            assertThatThrownBy(() -> placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup())
                    .promo(Promo.NEWYEAR15)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Промокод NEWYEAR15 истёк");
        }
    }

    @Configuration
    static class ExtraPaidSubscriberConfig {
        @Bean
        PaidSpy paidSpy() {
            return new PaidSpy();
        }
    }

    static class PaidSpy {
        final List<OrderPaid> received = new ArrayList<>();

        @EventListener
        void on(OrderPaid event) {
            received.add(event);
        }
    }

    @Test
    void новый_подписчик_ловит_OrderPaid_без_правки_PayOrder_и_OrderFlowConfig() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedClockDec10Config.class, ExtraPaidSubscriberConfig.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            PaidSpy spy = context.getBean(PaidSpy.class);

            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            Order placed = placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Кружка", 1, rubles(350))
                    .delivery(new Pickup()));

            payOrder.pay(placed.id(), rubles(350));

            assertThat(spy.received).containsExactly(new OrderPaid(placed));
        }
    }

    @Test
    void Main_run_печатает_ожидаемый_сценарий_и_отчёты() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedClockDec10Config.class)) {
            Main.run(context);
        } finally {
            System.setOut(original);
        }
        String output = buffer.toString(StandardCharsets.UTF_8);

        assertThat(output).contains(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                "[EMAIL anna@example.ru] Заказ ORD-1 оплачен",
                "[EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 3 дн.",
                "Заказов: 4, экспресс: 1, выручка: 66075.70 руб., крупнейший: ORD-3",
                "id;status;total_kopecks"
        );
    }
}
