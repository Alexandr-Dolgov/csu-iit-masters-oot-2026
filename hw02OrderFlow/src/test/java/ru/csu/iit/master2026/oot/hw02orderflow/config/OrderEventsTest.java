package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Новый подписчик подключается новым бином: ни PayOrder, ни OrderFlowConfig о нём не знают. */
class OrderEventsTest {

    static final class Analytics {
        final List<Order> paid = new ArrayList<>();

        @EventListener
        public void on(OrderPaid event) {
            paid.add(event.order());
        }
    }

    static final class BrokenAnalytics {
        @EventListener
        public void on(OrderPaid event) {
            throw new IllegalStateException("аналитика недоступна");
        }
    }

    @Configuration
    static class WithAnalytics {
        @Bean
        Analytics analytics() {
            return new Analytics();
        }
    }

    @Configuration
    static class WithBrokenAnalytics {
        @Bean
        BrokenAnalytics analytics() {
            return new BrokenAnalytics();
        }
    }

    @Test
    void свой_подписчик_получает_оплату() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, WithAnalytics.class)) {
            Order order = context.getBean(PlaceOrder.class).place(mug());
            context.getBean(PayOrder.class).pay(order.id(), order.total());

            assertThat(context.getBean(Analytics.class).paid).containsExactly(order);
        }
    }

    @Test
    void сбой_подписчика_доходит_до_вызывающего_но_оплата_уже_сохранена() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, WithBrokenAnalytics.class)) {
            Order order = context.getBean(PlaceOrder.class).place(mug());

            assertThatThrownBy(() -> context.getBean(PayOrder.class).pay(order.id(), order.total()))
                    .hasMessage("аналитика недоступна");
            assertThat(context.getBean(OrderRepository.class).find(order.id()).orElseThrow().status())
                    .isEqualTo(OrderStatus.PAID);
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
