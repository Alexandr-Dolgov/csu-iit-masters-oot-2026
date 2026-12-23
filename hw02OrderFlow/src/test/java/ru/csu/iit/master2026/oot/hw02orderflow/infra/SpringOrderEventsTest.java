package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** Событие проходит через Spring-контекст и доходит и до штатного, и до нового подписчика. */
class SpringOrderEventsTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Configuration
    static class OwnConfig {

        @Bean
        @Primary
        Notifier recordingNotifier() {
            return new RecordingNotifier();
        }

        @Bean
        PaidCapture paidCapture() {
            return new PaidCapture();
        }
    }

    static final class PaidCapture {

        final List<OrderPaid> events = new ArrayList<>();

        @EventListener
        void onOrderPaid(OrderPaid event) {
            events.add(event);
        }
    }

    @Test
    void новый_подписчик_ловит_OrderPaid_без_правки_PayOrder_и_OrderFlowConfig() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(OrderFlowConfig.class, OwnConfig.class)) {
            PlaceOrder placeOrder = context.getBean(PlaceOrder.class);
            PayOrder payOrder = context.getBean(PayOrder.class);
            OrderRepository orders = context.getBean(OrderRepository.class);
            RecordingNotifier notifier = (RecordingNotifier) context.getBean(Notifier.class);
            PaidCapture capture = context.getBean(PaidCapture.class);

            Order order = placeOrder.place(Order.builder()
                    .customer(anna).item("Чайник", 1, rubles(2490))
                    .delivery(new CourierDelivery()));
            payOrder.pay(order.id(), order.total());

            assertThat(orders.find(order.id())).contains(order);
            assertThat(notifier.events).containsExactly("placed ORD-1", "paid ORD-1");
            assertThat(capture.events).hasSize(1);
            assertThat(capture.events.getFirst().order()).isSameAs(order);
        }
    }
}
