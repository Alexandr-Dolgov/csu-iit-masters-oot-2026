package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class PayOrderTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void при_оплате_публикуется_OrderPaid() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);

        List<OrderEvent> published = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, published::add);

        payOrder.pay(order.id(), rubles(2790));

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(published).containsExactly(new OrderPaid(order));
    }

    @Test
    void при_ошибке_оплаты_событие_не_публикуется() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);

        List<OrderEvent> published = new ArrayList<>();
        PayOrder payOrder = new PayOrder(orders, published::add);

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(published).isEmpty();
    }
}
