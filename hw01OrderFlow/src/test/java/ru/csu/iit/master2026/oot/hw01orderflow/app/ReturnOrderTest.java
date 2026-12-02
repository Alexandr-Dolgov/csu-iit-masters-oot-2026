package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

public class ReturnOrderTest {
    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+78005553535"
    );

    @Test
    void отправленный_заказ_можно_вернуть() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repository, notifier);

        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        order.pay();
        order.ship();

        ReturnOrder returnOrder = new ReturnOrder(repository, notifier);
        returnOrder.returnOrder(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
        assertThat(order.status().paid()).isFalse();
        assertThat(repository.find(order.id())).contains(order);

        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "cancelled ORD-1 refund 650.00 руб."
        );
    }

    @Test
    void новый_заказ_нельзя_вернуть() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repository, notifier);

        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        ReturnOrder returnOrder = new ReturnOrder(repository, notifier);

        assertThatThrownBy(() -> returnOrder.returnOrder(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void возвращённый_заказ_нельзя_вернуть_повторно() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repository, notifier);

        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        order.pay();
        order.ship();

        ReturnOrder returnOrder = new ReturnOrder(repository, notifier);
        returnOrder.returnOrder(order.id());

        assertThatThrownBy(() -> returnOrder.returnOrder(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "cancelled ORD-1 refund 650.00 руб."
        );
    }

    @Test
    void возвращённый_заказ_не_входит_в_выручку() {
        InMemoryOrderRepository repository = new InMemoryOrderRepository();
        RecordingNotifier notifier = new RecordingNotifier();
        PlaceOrder placeOrder = new PlaceOrder(repository, notifier);

        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        order.pay();
        order.ship();

        new ReturnOrder(repository, notifier).returnOrder(order.id());

        assertThat(new TextSalesReport(repository).render())
                .contains("выручка: 0.00 руб.");
    }
}
