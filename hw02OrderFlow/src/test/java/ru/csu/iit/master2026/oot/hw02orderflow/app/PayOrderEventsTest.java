package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class PayOrderEventsTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void публикация_OrderPaid_работает_без_контейнера_через_лямбду() {
        OrderRepository orders = new InMemoryOrderRepository();
        List<OrderEvent> published = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, published::add);

        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup())
                .build(orders.nextId());
        orders.save(order);

        payOrder.pay(order.id(), rubles(350));

        assertThat(published).containsExactly(new OrderPaid(order));
    }

    @Test
    void при_неверной_сумме_событие_не_публикуется() {
        OrderRepository orders = new InMemoryOrderRepository();
        List<OrderEvent> published = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, published::add);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(published).isEmpty();
    }
}
