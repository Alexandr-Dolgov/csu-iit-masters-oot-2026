package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvent;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class SpringOrderEventsTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @Configuration
    static class WithPaidNotifier {

        @Bean
        Notifier notifier() {
            return mock(Notifier.class);
        }

        @Bean
        OrderPaidNotifier orderPaidNotifier(Notifier notifier) {
            return new OrderPaidNotifier(notifier);
        }
    }

    @Configuration
    static class WithShippedNotifier {

        @Bean
        Notifier notifier() {
            return mock(Notifier.class);
        }

        @Bean
        OrderShippedNotifier orderShippedNotifier(Notifier notifier) {
            return new OrderShippedNotifier(notifier);
        }
    }

    @Test
    void адаптер_передаёт_событие_в_ApplicationEventPublisher() {
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        OrderEvent event = new OrderPaid(order);

        new SpringOrderEvents(publisher).publish(event);

        verify(publisher).publishEvent(event);
        verifyNoMoreInteractions(publisher);
    }

    @Test
    void Spring_находит_подписчика_по_EventListener_и_вызывает_orderPaid() {
        try (var context = new AnnotationConfigApplicationContext(WithPaidNotifier.class)) {
            Notifier notifier = context.getBean(Notifier.class);

            context.publishEvent(new OrderPaid(order));

            verify(notifier).orderPaid(order);
            verifyNoMoreInteractions(notifier);
        }
    }

    @Test
    void Spring_находит_подписчика_Shipped_по_EventListener_и_вызывает_orderShipped() {
        try (var context = new AnnotationConfigApplicationContext(WithShippedNotifier.class)) {
            Notifier notifier = context.getBean(Notifier.class);

            context.publishEvent(new OrderShipped(order));

            verify(notifier).orderShipped(order);
            verifyNoMoreInteractions(notifier);
        }
    }

    @Test
    void конструкторы_не_принимают_null() {
        assertThatThrownBy(() -> new SpringOrderEvents(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new OrderPaidNotifier(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new OrderShippedNotifier(null))
                .isInstanceOf(NullPointerException.class);
    }
}
