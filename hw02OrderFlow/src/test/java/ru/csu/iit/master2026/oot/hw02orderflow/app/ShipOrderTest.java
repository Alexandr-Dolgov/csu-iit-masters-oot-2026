package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class ShipOrderTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));
    private final OrderRepository orders = mock(OrderRepository.class);
    private final List<OrderEvent> events = new ArrayList<>();
    private final ShipOrder shipOrder = new ShipOrder(orders, events::add);

    @Test
    void событие_публикуется_один_раз_после_сохранения_отправленного_заказа() {
        order.pay();
        when(orders.find(order.id())).thenReturn(Optional.of(order));
        ShipOrder shipping = new ShipOrder(orders, event -> {
            verify(orders).save(order);
            assertThat(order.status()).isEqualTo(OrderStatus.SHIPPED);
            events.add(event);
        });

        shipping.ship(order.id());

        assertThat(events).containsExactly(new OrderShipped(order));
    }

    @Test
    void для_отсутствующего_заказа_события_нет() {
        when(orders.find(order.id())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> shipOrder.ship(order.id())).isInstanceOf(IllegalArgumentException.class);
        assertThat(events).isEmpty();
    }

    @Test
    void неоплаченный_заказ_не_отправляется() {
        when(orders.find(order.id())).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> shipOrder.ship(order.id())).isInstanceOf(IllegalStateException.class);
        assertThat(events).isEmpty();
    }

    @Test
    void повторная_отправка_не_создаёт_второе_событие() {
        order.pay();
        when(orders.find(order.id())).thenReturn(Optional.of(order));
        shipOrder.ship(order.id());

        assertThatThrownBy(() -> shipOrder.ship(order.id())).isInstanceOf(IllegalStateException.class);
        assertThat(events).containsExactly(new OrderShipped(order));
    }

    @Test
    void при_ошибке_сохранения_события_нет() {
        order.pay();
        when(orders.find(order.id())).thenReturn(Optional.of(order));
        IllegalStateException failure = new IllegalStateException("Хранилище недоступно");
        doThrow(failure).when(orders).save(order);

        assertThatThrownBy(() -> shipOrder.ship(order.id())).isSameAs(failure);
        assertThat(events).isEmpty();
    }
}
