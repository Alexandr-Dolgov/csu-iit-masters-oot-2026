package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderEventsTest {

    static class TestListener {

        final List<OrderPaid> events = new ArrayList<>();

        @EventListener
        public void onOrderPaid(OrderPaid event) {
            events.add(event);
        }
    }

    @Configuration
    static class TestConfig {

        @Bean
        public TestListener testListener() {
            return new TestListener();
        }
    }

    @Test
    void дополнительный_подписчик_получает_событие_оплаты() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class, TestConfig.class)) {

            OrderRepository orders = context.getBean(OrderRepository.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            TestListener listener = context.getBean(TestListener.class);

            Customer anna = new Customer(
                    new CustomerId("c-1"),
                    "Анна",
                    new Email("anna@example.ru"),
                    "+79000000001"
            );

            Order order = Order.builder()
                    .customer(anna)
                    .item("Чайник", 1, rubles(2990))
                    .delivery(new Pickup())
                    .build(orders.nextId());

            orders.save(order);

            payOrder.pay(order.id(), order.total());

            assertThat(listener.events).containsExactly(new OrderPaid(order));
        }
    }
}