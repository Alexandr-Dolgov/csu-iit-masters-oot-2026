package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.*;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderPaidListenerMockitoTest {

    static class TestConfig {
        @Bean
        @Primary
        Notifier testNotifier() {
            return mock(Notifier.class);
        }

        @Bean
        PaymentHistory paymentHistory() {
            return new PaymentHistory();
        }
    }

    static class PaymentHistory {
        final List<OrderPaid> payments = new ArrayList<>();

        @EventListener
        public void recordPayment(OrderPaid event) {
            payments.add(event);
        }
    }

    @Test
    void оплату_получают_уведомитель_и_дополнительный_подписчик() {
        try (var context = new AnnotationConfigApplicationContext(OrderFlowConfig.class,
                OrderFlowConfigTest.TestClockConfig.class, TestConfig.class)) {
            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            Order order = context.getBean(PlaceOrder.class).place(Order.builder()
                    .customer(anna).item("Чайник", 1, rubles(2490)).delivery(new CourierDelivery()));

            context.getBean(PayOrder.class).pay(order.id(), order.total());

            verify(context.getBean(Notifier.class)).orderPaid(order);
            assertThat(context.getBean(PaymentHistory.class).payments).containsExactly(new OrderPaid(order));
        }
    }
}
