package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** ShipOrder без контейнера: OrderEvents — лямбда, складывающая события в список. */
class ShipOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> published = new ArrayList<>();
    private final ShipOrder shipOrder = new ShipOrder(orders, published::add);

    @Test
    void отправка_публикует_OrderShipped_и_сохраняет_заказ() {
        Order order = savedOrder(true);

        shipOrder.ship(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(published).containsExactly(new OrderShipped(order));
    }

    @Test
    void неизвестный_заказ_не_публикует_событие() {
        assertThatThrownBy(() -> shipOrder.ship(new OrderId("ORD-404")))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(published).isEmpty();
    }

    @Test
    void неоплаченный_заказ_не_публикует_событие_и_не_меняет_статус() {
        Order order = savedOrder(false);

        assertThatThrownBy(() -> shipOrder.ship(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(published).isEmpty();
    }

    @Test
    void повторная_отправка_не_публикует_второе_событие() {
        Order order = savedOrder(true);
        shipOrder.ship(order.id());

        assertThatThrownBy(() -> shipOrder.ship(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(published).containsExactly(new OrderShipped(order));
    }

    private Order savedOrder(boolean paid) {
        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup())
                .build(orders.nextId());
        if (paid) {
            order.pay();
        }
        orders.save(order);
        return order;
    }
}
