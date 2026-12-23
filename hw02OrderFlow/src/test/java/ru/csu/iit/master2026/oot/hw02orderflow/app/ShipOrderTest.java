package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShipOrderTest {

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    @Test
    void отправка_оплаченного_заказа_меняет_статус_и_публикует_событие() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, Money.rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        order.pay();
        orders.save(order);

        List<OrderEvent> published = new ArrayList<>();
        ShipOrder shipOrder = new ShipOrder(orders, published::add);

        shipOrder.ship(order.id());

        assertThat(orders.find(order.id())).get().extracting(Order::status).isEqualTo(OrderStatus.SHIPPED);
        assertThat(published).containsExactly(new OrderShipped(order));
    }

    @Test
    void отправка_неоплаченного_заказа_не_публикует_событие() {
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, Money.rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);

        List<OrderEvent> published = new ArrayList<>();
        ShipOrder shipOrder = new ShipOrder(orders, published::add);

        assertThatThrownBy(() -> shipOrder.ship(order.id()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(published).isEmpty();
    }
}
