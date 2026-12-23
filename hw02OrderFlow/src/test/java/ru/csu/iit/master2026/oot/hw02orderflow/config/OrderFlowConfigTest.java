package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CancelOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.CsvSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Main;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.SalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.app.ShipOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderFlowConfigTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void бины_находятся_по_классу() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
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
    void сценарии_и_отчёты_работают_с_одним_хранилищем() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            OrderRepository orders = context.getBean(OrderRepository.class);

            Order order = placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Кружка", 1, rubles(350))
                    .delivery(new CourierDelivery()));

            assertThat(orders.find(order.id())).contains(order);
            assertThat(context.getBean(TextSalesReport.class).render()).contains("ORD-1");
            assertThat(context.getBean(CsvSalesReport.class).render()).contains("ORD-1");
        }
    }

    @Test
    void getBean_salesReport_падает_два_кандидата() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            assertThatThrownBy(() -> context.getBean(SalesReport.class))
                    .isInstanceOf(NoUniqueBeanDefinitionException.class);
        }
    }

    @Test
    void main_run_печатает_прежний_вывод() {
        String out = capture(() -> {
            try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
                Main.run(context);
            }
        });

        assertThat(out.replace("\r\n", "\n")).isEqualTo("""
                [EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.
                [EMAIL anna@example.ru] Заказ ORD-1 оплачен
                [EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 3 дн.
                [EMAIL boris@example.ru] Борис, заказ ORD-2 принят. Сумма: 3594.70 руб.
                [EMAIL boris@example.ru] Заказ ORD-2 оплачен
                [SMS +79000000003] Вера, заказ ORD-3 принят. Сумма: 58991.00 руб. Экспресс-доставка: привезём завтра.
                [EMAIL vera@example.ru] Заказ ORD-3 оплачен
                [SMS +79000000003] Заказ ORD-3 передан в доставку, срок 1 дн.
                [EMAIL anna@example.ru] Анна, заказ ORD-4 принят. Сумма: 3190.00 руб.
                ORD-1  SHIPPED   3490.00 руб.
                ORD-2  PAID      3594.70 руб.
                ORD-3  SHIPPED   58991.00 руб.
                ORD-4  NEW       3190.00 руб.
                Заказов: 4, экспресс: 1, выручка: 66075.70 руб., крупнейший: ORD-3

                id;status;total_kopecks
                ORD-1;SHIPPED;349000
                ORD-2;PAID;359470
                ORD-3;SHIPPED;5899100
                ORD-4;NEW;319000
                TOTAL;4;6607570
                """);
    }

    @Test
    void primary_clock_подменяет_часы_без_правки_конфигурации() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, FixedJanuaryClock.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);

            assertThatThrownBy(() -> placeOrder.place(Order.builder()
                    .customer(anna)
                    .item("Кружка", 1, rubles(350))
                    .delivery(new CourierDelivery())
                    .promo(Promo.NEWYEAR15)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Промокод NEWYEAR15 истёк");
        }
    }

    @Configuration
    static class FixedJanuaryClock {

        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2027-01-01T00:00:00+05:00"),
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
