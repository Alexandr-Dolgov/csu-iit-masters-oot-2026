package ru.csu.iit.master2026.oot.hw02orderflow.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.app.PayOrder;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderEventsTest {

    @Configuration
    static class AdditionalConfig {
        @Bean
        RecordingListener recordingListener() {
            return new RecordingListener();
        }

        @Bean
        @Primary
        Notifier testNotifier() {
            return mock(Notifier.class);
        }
    }

    static class RecordingListener {
        final List<OrderPaid> events = new ArrayList<>();

        @EventListener
        public void onOrderPaid(OrderPaid event) {
            events.add(event);
        }
    }

    private final AnnotationConfigApplicationContext context =
            new AnnotationConfigApplicationContext(OrderFlowConfig.class, AdditionalConfig.class);
    private final RecordingListener listener = context.getBean(RecordingListener.class);
    private final Notifier notifier = context.getBean(Notifier.class);
    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));

    @AfterEach
    void closeContext() {
        context.close();
    }

    @Test
    void публикация_через_порт_доставляет_событие_подписчику_spring() {
        order.pay();
        OrderPaid event = new OrderPaid(order);

        context.getBean(OrderEvents.class).publish(event);

        assertThat(listener.events).singleElement().isSameAs(event);
    }

    @Test
    void после_оплаты_оба_подписчика_срабатывают_по_одному_разу() {
        context.getBean(OrderRepository.class).save(order);

        context.getBean(PayOrder.class).pay(order.id(), order.total());

        assertThat(listener.events).containsExactly(new OrderPaid(order));
        verify(notifier).orderPaid(order);
        verifyNoMoreInteractions(notifier);
    }

    @Test
    void при_отклонённой_оплате_подписчики_не_вызываются() {
        context.getBean(OrderRepository.class).save(order);
        PayOrder payOrder = context.getBean(PayOrder.class);

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(listener.events).isEmpty();
        verifyNoInteractions(notifier);
    }
}
