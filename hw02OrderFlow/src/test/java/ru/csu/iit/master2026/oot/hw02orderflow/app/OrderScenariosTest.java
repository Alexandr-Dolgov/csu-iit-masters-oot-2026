package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import ru.csu.iit.master2026.oot.hw02orderflow.config.OrderFlowConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderItem;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderScenariosTest {

    @Configuration
    @Import(OrderFlowConfig.class)
    static class TestConfig {

        @Bean
        @Primary
        Clock testClock() {
            return TestClocks.DEC_10;
        }

        @Bean
        RecordingNotifier recordingNotifier() {
            return new RecordingNotifier();
        }

        @Bean
        @Primary
        Notifier testNotifier(RecordingNotifier recordingNotifier) {
            return new CompositeNotifier(recordingNotifier, new RefundNotifier());
        }
    }

    private AnnotationConfigApplicationContext context;

    private PlaceOrder placeOrder;
    private PayOrder payOrder;
    private CancelOrder cancelOrder;
    private OrderRepository orders;
    private RecordingNotifier events;

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);

        placeOrder = context.getBean(PlaceOrder.class);
        payOrder = context.getBean(PayOrder.class);
        cancelOrder = context.getBean(CancelOrder.class);
        orders = context.getBean(OrderRepository.class);
        events = context.getBean(RecordingNotifier.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void заказ_сохранён_и_клиент_уведомлён() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new ExpressDelivery()));

        assertThat(orders.find(order.id())).contains(order);
        assertThat(events.events).containsExactly("placed ORD-1");
    }

    @Test
    void оплата_не_по_чеку_отклоняется() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void отмена_оплаченного_возвращает_деньги() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(64990));

        cancelOrder.cancel(order.id());

        assertThat(events.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 64990.00 руб.");
    }
}
