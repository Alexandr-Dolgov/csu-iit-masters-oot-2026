package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShipOrderTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, Money.rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> events = new ArrayList<>();
    private final ShipOrder shipOrder = new ShipOrder(orders, events::add);

    @Test
    void отправка_публикует_событие() {
        order.pay();
        orders.save(order);

        shipOrder.ship(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(events).containsExactly(new OrderShipped(order));
    }

    @Test
    void неоплаченный_не_отправить_и_события_нет() {
        orders.save(order);

        assertThatThrownBy(() -> shipOrder.ship(order.id())).isInstanceOf(IllegalStateException.class);
        assertThat(events).isEmpty();
    }
}
