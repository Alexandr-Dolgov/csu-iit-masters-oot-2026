package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

/** PayOrder без контейнера: OrderEvents — лямбда, складывающая события в список. */
class PayOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> published = new ArrayList<>();
    private final PayOrder payOrder = new PayOrder(orders, published::add);

    @Test
    void оплата_публикует_OrderPaid_и_сохраняет_оплаченный_заказ() {
        Order order = savedOrder();

        payOrder.pay(order.id(), rubles(64990));

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(orders.find(order.id())).contains(order);
        assertThat(published).containsExactly(new OrderPaid(order));
    }

    @Test
    void неверная_сумма_не_публикует_событие_и_не_меняет_заказ() {
        Order order = savedOrder();

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(published).isEmpty();
    }

    @Test
    void неизвестный_заказ_не_публикует_событие() {
        assertThatThrownBy(() -> payOrder.pay(new OrderId("ORD-404"), rubles(64990)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(published).isEmpty();
    }

    private Order savedOrder() {
        Order order = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
        orders.save(order);
        return order;
    }
}
