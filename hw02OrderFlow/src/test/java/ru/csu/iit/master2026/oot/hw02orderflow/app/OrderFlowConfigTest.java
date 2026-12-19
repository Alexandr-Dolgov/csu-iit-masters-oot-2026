package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderFlowConfigTest {

    @Test
    void scenariosAndReportsShareTheRepository() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedTime.class)) {
            Order order = context.getBean(PlaceOrder.class).place(draft(Promo.NONE));
            context.getBean(PayOrder.class).pay(order.id(), order.total());
            context.getBean(ShipOrder.class).ship(order.id());
            Order cancelled = context.getBean(PlaceOrder.class).place(draft(Promo.NONE));
            context.getBean(CancelOrder.class).cancel(cancelled.id());

            assertThat(context.getBean(OrderRepository.class).findAll()).containsExactly(order, cancelled);
            assertThat(context.getBean(TextSalesReport.class).render()).contains("ORD-1  SHIPPED", "ORD-2  CANCELLED");
            assertThat(context.getBean(CsvSalesReport.class).render()).contains(
                    "ORD-1;SHIPPED;100000", "ORD-2;CANCELLED;100000");
        }
    }

    @Test
    void primaryClockControlsPromoExpiration() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FixedTime.class)) {
            assertThatThrownBy(() -> context.getBean(PlaceOrder.class).place(draft(Promo.NEWYEAR15)))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Промокод NEWYEAR15 истёк");
            assertThat(context.getBean(OrderRepository.class).findAll()).isEmpty();
        }
    }

    private static Order.Builder draft(Promo promo) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(1000))
                .delivery(new Pickup())
                .promo(promo);
    }

    @Configuration
    static class FixedTime {

        @Bean
        @Primary
        Clock fixedClock() {
            return TestClocks.JAN_1;
        }
    }
}
