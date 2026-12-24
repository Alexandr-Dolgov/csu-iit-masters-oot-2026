package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderItem;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderScenariosTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));

    private final TestInfrastructure infra = new TestInfrastructure();
    private final List<OrderEvent> events = new ArrayList<>();
    private final PlaceOrder placeOrder = new PlaceOrder(infra.orders(), infra.notifier(), TestClocks.DEC_10);
    private final PayOrder payOrder = new PayOrder(infra.orders(), events::add);
    private final CancelOrder cancelOrder = new CancelOrder(infra.orders(), events::add);

    @Test
    void заказ_сохранён_и_клиент_уведомлён() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new ExpressDelivery()));

        assertThat(infra.orders.find(order.id())).contains(order);
        assertThat(infra.notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void оплата_не_по_чеку_отклоняется() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
    }

    @Test
    void отмена_оплаченного_возвращает_деньги() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new CourierDelivery()));
        payOrder.pay(order.id(), rubles(64990));

        assertThat(events).hasSize(1);
        assertThat(events.get(0)).isInstanceOf(OrderPaid.class);

        cancelOrder.cancel(order.id());

        assertThat(events).hasSize(2);
        assertThat(events.get(1)).isInstanceOf(OrderCancelled.class);
        OrderCancelled cancelled = (OrderCancelled) events.get(1);
        assertThat(cancelled.order().id()).isEqualTo(order.id());
        assertThat(cancelled.refund()).isEqualTo(rubles(64990));
    }
}
