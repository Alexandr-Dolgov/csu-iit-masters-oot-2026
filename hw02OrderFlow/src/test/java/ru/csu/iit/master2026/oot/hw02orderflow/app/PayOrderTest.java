package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** PayOrder без контейнера: события доставляет лямбда. */
class PayOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void оплата_публикует_событие_OrderPaid() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);
        List<OrderEvent> events = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, events::add);

        payOrder.pay(order.id(), order.total());

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(events).hasSize(1);
        assertThat(events.get(0)).isInstanceOf(OrderPaid.class);
        assertThat(((OrderPaid) events.get(0)).order()).isSameAs(order);
    }

    @Test
    void неверная_сумма_не_публикует_событие() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna).item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);
        List<OrderEvent> events = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, events::add);

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(events).isEmpty();
    }
}
