package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

public class ReturnOrderTest {
    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<Money> refunds = new ArrayList<>();

    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final Notifier notifier = new Notifier() {
        @Override
        public void orderPlaced(Order order) {}

        @Override
        public void orderPaid(Order order) {}

        @Override
        public void orderShipped(Order order) {}

        @Override
        public void orderCancelled(Order order, Money refund) {
            refunds.add(refund);
        }
    };

    private final PlaceOrder placeOrder = new PlaceOrder(repository, notifier);
    private final ReturnOrder returnOrder = new ReturnOrder(repository, notifier);

    @Test
    void отправленный_заказ_можно_вернуть_с_возвратом_средств() {
        Order order = new PlaceOrder(repository, notifier).place(Order.builder()
                .customer(anna)
                .item("Кружка", 2, rubles(350))
                .delivery(new CourierDelivery()));
        order.pay();
        order.ship();

        returnOrder.returnOrder(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
        assertThat(String.valueOf(order.status())).isEqualTo("RETURNED");
        assertThat(order.status().paid()).isFalse();
        assertThat(refunds).containsExactly(rubles(1000));
    }

    @Test
    void нельзя_вернуть_неотправленный_заказ() {
        Order placed = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new Pickup()));
        Order paid = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup()));
        paid.pay();
        Order cancelled = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new Pickup()));
        cancelled.cancel();

        assertThatThrownBy(() -> returnOrder.returnOrder(placed.id()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(placed.status()).isEqualTo(OrderStatus.NEW);

        assertThatThrownBy(() -> returnOrder.returnOrder(paid.id()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(paid.status()).isEqualTo(OrderStatus.PAID);

        assertThatThrownBy(() -> returnOrder.returnOrder(cancelled.id()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);

        assertThat(refunds).isEmpty();
    }

    @Test
    void из_RETURNED_не_переходит() {
        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
        order.pay();
        order.ship();
        order.returnOrder();

        assertThatThrownBy(order::pay).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::ship).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::cancel).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(order::returnOrder).isInstanceOf(IllegalStateException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
    }

    @Test
    void статус_RETURNED_в_выручку_не_входит() {
        Notifier notifier = new RecordingNotifier();
        Order order = new PlaceOrder(repository, notifier).place(Order.builder()
                .customer(anna)
                .item("Кружка", 2, rubles(350))
                .delivery(new Pickup()));
        order.pay();
        order.ship();
        new ReturnOrder(repository, notifier).returnOrder(order.id());

        assertThat(new TextSalesReport(repository).render())
                .contains("ORD-1  RETURNED  700.00 руб.")
                .contains("выручка: 0.00 руб.");
    }
}
