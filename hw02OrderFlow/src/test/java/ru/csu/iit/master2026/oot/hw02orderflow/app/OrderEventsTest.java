package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class OrderEventsTest {

    @Test
    void publishesOnlyAfterPaymentHasBeenSaved() {
        OrderRepository orders = mock(OrderRepository.class);
        Order order = draft().build(new OrderId("ORD-1"));
        when(orders.find(order.id())).thenReturn(Optional.of(order));
        List<OrderEvent> events = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, event -> {
            verify(orders).save(order);
            assertThat(order.status()).isEqualTo(OrderStatus.PAID);
            events.add(event);
        });

        assertThatThrownBy(() -> payOrder.pay(order.id(), Money.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThat(events).isEmpty();

        payOrder.pay(order.id(), order.total());

        assertThat(events).containsExactly(new OrderPaid(order));
    }

    @Test
    void contextDeliversToAnAdditionalSubscriber() {
        try (var context = new AnnotationConfigApplicationContext(
                OrderFlowConfig.class, OrderFlowConfigTest.FixedTime.class, ExtraListenerConfig.class)) {
            Order order = context.getBean(PlaceOrder.class).place(draft());
            context.getBean(PayOrder.class).pay(order.id(), order.total());

            assertThat(context.getBean(PaidOrders.class).events).containsExactly(new OrderPaid(order));
        }
    }

    private static Order.Builder draft() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(1000))
                .delivery(new Pickup());
    }

    @Configuration
    static class ExtraListenerConfig {

        @Bean
        PaidOrders paidOrders() {
            return new PaidOrders();
        }
    }

    static class PaidOrders {

        private final List<OrderPaid> events = new ArrayList<>();

        @EventListener
        public void onPaid(OrderPaid event) {
            events.add(event);
        }
    }
}
