package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import org.springframework.context.event.EventListener;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class OrderFlowConfigTest {

    static class TestConfig {
        final List<OrderId> paid = new ArrayList<>();

        @EventListener
        public void onPayment(OrderPaid event) {
            paid.add(event.order().id());
        }

        @Bean
        @Primary
        Clock fixedClock() {
            return TestClocks.JAN_1;
        }
    }

    @Test
    void mainUsesOneRepositoryForAllScenariosAndReports() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestConfig.class)) {
            Main.run(context);
            assertThat(context.getBean(TestConfig.class).paid).containsExactly(
                    new OrderId("ORD-1"), new OrderId("ORD-2"), new OrderId("ORD-3"));
            var orders = context.getBean(OrderRepository.class);
            assertThat(orders.findAll()).extracting(Order::status)
                    .containsExactly(OrderStatus.SHIPPED, OrderStatus.PAID, OrderStatus.SHIPPED, OrderStatus.NEW);
            assertThat(context.getBean(TextSalesReport.class).render()).contains("66075.70 руб.");
            assertThat(context.getBean(CsvSalesReport.class).render()).contains("TOTAL;4;6607570");
            context.getBean(CancelOrder.class).cancel(new OrderId("ORD-4"));
            assertThat(orders.find(new OrderId("ORD-4")).orElseThrow().status()).isEqualTo(OrderStatus.CANCELLED);
        }
    }

    @Test
    void usesPrimaryClockForPromo() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestConfig.class)) {
            var draft = Order.builder().customer(new Customer(new CustomerId("c-1"), "Анна",
                            new Email("a@example.ru"), "+79000000001"))
                    .item("Кружка", 1, Money.rubles(350)).delivery(new Pickup()).promo(Promo.NEWYEAR15);
            assertThatIllegalArgumentException().isThrownBy(() -> context.getBean(PlaceOrder.class).place(draft))
                    .withMessage("Промокод NEWYEAR15 истёк");
            assertThat(context.getBean(OrderRepository.class).findAll()).isEmpty();
        }
    }
}
