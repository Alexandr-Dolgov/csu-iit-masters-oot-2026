package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import ru.csu.iit.master2026.oot.hw02orderflow.config.TestConfig;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** Отмена заказа: сценарии и подписчики берутся из контекста. */
class CancelOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    private AnnotationConfigApplicationContext context;
    private PlaceOrder placeOrder;
    private PayOrder payOrder;
    private CancelOrder cancelOrder;
    private OrderRepository orders;
    private RecordingNotifier notifier;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        placeOrder = context.getBean(PlaceOrder.class);
        payOrder = context.getBean(PayOrder.class);
        cancelOrder = context.getBean(CancelOrder.class);
        orders = context.getBean(OrderRepository.class);
        notifier = (RecordingNotifier) context.getBean(Notifier.class);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void отмена_оплаченного_возвращает_деньги_и_уведомляет_клиента() {
        Order order = placeOrder.place(Order.builder()
                .customer(anna).item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery()));
        payOrder.pay(order.id(), order.total());

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 65490.00 руб.");
    }

    @Test
    void отмена_неоплаченного_ничего_не_возвращает() {
        Order order = placeOrder.place(Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery()));

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "cancelled ORD-1 refund 0.00 руб.");
    }

    @Test
    void неизвестный_заказ_не_отменяется() {
        assertThatThrownBy(() -> cancelOrder.cancel(new OrderId("ORD-9")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(notifier.events).isEmpty();
    }
}
