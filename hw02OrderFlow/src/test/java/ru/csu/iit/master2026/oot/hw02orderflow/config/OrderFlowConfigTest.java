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
import ru.csu.iit.master2026.oot.hw02orderflow.app.TextSalesReport;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Promo;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderFlowConfigTest {

    /** Подмена часов без правки конфигурации: @Primary выигрывает у основного бина. */
    @Configuration
    static class FirstOfJanuary {
        @Bean
        @Primary
        Clock stoppedClock() {
            return Clock.fixed(Instant.parse("2027-01-01T00:00:00+05:00"), ZoneId.of("Asia/Yekaterinburg"));
        }
    }

    @Test
    void сценарии_и_отчёты_работают_с_одним_хранилищем() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            Order order = context.getBean(PlaceOrder.class).place(mug());
            context.getBean(PayOrder.class).pay(order.id(), order.total());

            assertThat(context.getBean(OrderRepository.class).find(order.id())).contains(order);
            assertThat(context.getBean(TextSalesReport.class).render()).contains("ORD-1  PAID");
            assertThat(context.getBean(CsvSalesReport.class).render()).contains("ORD-1;PAID;35000");

            context.getBean(CancelOrder.class).cancel(order.id());
            assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        }
    }

    @Test
    void у_каждого_контекста_своё_хранилище() {
        try (var one = new AnnotationConfigApplicationContext(OrderFlowConfig.class);
             var two = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            assertThat(one.getBean(OrderRepository.class)).isNotSameAs(two.getBean(OrderRepository.class));
        }
    }

    @Test
    void часы_подменяются_своим_бином() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, FirstOfJanuary.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);

            assertThatThrownBy(() -> placeOrder.place(mug().promo(Promo.NEWYEAR15)))
                    .hasMessage("Промокод NEWYEAR15 истёк");
        }
    }

    @Test
    void отчёт_по_общему_типу_не_найти_кандидатов_два() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class)) {
            assertThatThrownBy(() -> context.getBean(SalesReport.class))
                    .isInstanceOf(NoUniqueBeanDefinitionException.class);
        }
    }

    private static Order.Builder mug() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна",
                        new Email("anna@example.ru"), "+79000000001"))
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup());
    }
}
