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

/** Без контейнера: порт событий — функция, хватает ссылки на метод. */
class PayOrderTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, Money.rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> events = new ArrayList<>();

    @Test
    void оплата_публикует_событие_после_смены_статуса() {
        orders.save(order);
        List<OrderStatus> seen = new ArrayList<>();

        new PayOrder(orders, event -> {
            events.add(event);
            seen.add(order.status());
        }).pay(order.id(), Money.rubles(350));

        assertThat(events).containsExactly(new OrderPaid(order));
        assertThat(seen).containsExactly(OrderStatus.PAID);
    }

    @Test
    void неверная_сумма_события_нет() {
        orders.save(order);

        assertThatThrownBy(() -> new PayOrder(orders, events::add).pay(order.id(), Money.rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(events).isEmpty();
    }
}
