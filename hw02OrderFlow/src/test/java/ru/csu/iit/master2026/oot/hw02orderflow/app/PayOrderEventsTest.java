package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PayOrderEventsTest {

    private Order createOrder() {
        return Order.builder()
                .customer(new Customer(
                        new CustomerId("c-1"),
                        "Анна",
                        new Email("anna@example.ru"),
                        "+79000000001"))
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void publishesEventAfterPayment() {
        OrderRepository orders = new InMemoryOrderRepository();
        Order order = createOrder();
        orders.save(order);

        List<OrderEvent> events = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, events::add);

        payOrder.pay(order.id(), order.total());

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(events).containsExactly(new OrderPaid(order));
        assertThat(orders.find(order.id())).contains(order);
    }

    @Test
    void doesNotPublishWhenAmountIsWrong() {
        OrderRepository orders = new InMemoryOrderRepository();
        Order order = createOrder();
        orders.save(order);

        List<OrderEvent> events = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, events::add);

        assertThatThrownBy(() ->
                payOrder.pay(order.id(), Money.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(events).isEmpty();
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Configuration
    static class SubscriberConfig {

        @Bean
        public TestSubscriber testSubscriber() {
            return new TestSubscriber();
        }
    }

    static class TestSubscriber {

        final List<OrderPaid> received = new ArrayList<>();

        @EventListener
        public void onPaid(OrderPaid event) {
            received.add(event);
        }
    }

    @Test
    void newSubscriberReceivesEvent() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, SubscriberConfig.class)) {

            Order order = createOrder();

            OrderRepository orders =
                    context.getBean(OrderRepository.class);
            orders.save(order);

            PayOrder payOrder = context.getBean(PayOrder.class);
            TestSubscriber subscriber =
                    context.getBean(TestSubscriber.class);

            payOrder.pay(order.id(), order.total());

            assertThat(subscriber.received)
                    .containsExactly(new OrderPaid(order));
        }
    }
}