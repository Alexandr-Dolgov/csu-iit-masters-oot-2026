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
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.RefundNotifier;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderEvents;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderPaid;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderScenariosTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final List<OrderItem> laptop = List.of(new OrderItem("Ноутбук", 1, rubles(64990)));

    // Собираем вручную без интерфейса Infrastructure
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final Notifier compositeNotifier = new CompositeNotifier(new RefundNotifier(), notifier);

    // Один обработчик событий на оба типа
    private final OrderEvents events = event -> {
        if (event instanceof OrderPaid paid) {
            compositeNotifier.orderPaid(paid.order());
        } else if (event instanceof OrderShipped shipped) {
            compositeNotifier.orderShipped(shipped.order());
        }
    };

    private final PlaceOrder placeOrder = new PlaceOrder(orders, compositeNotifier, TestClocks.DEC_10);
    private final PayOrder payOrder = new PayOrder(orders, events);
    private final ShipOrder shipOrder = new ShipOrder(orders, events);
    private final CancelOrder cancelOrder = new CancelOrder(orders, compositeNotifier);

    @Test
    void заказ_сохранён_и_клиент_уведомлён() {
        Order order = placeOrder.place(
                Order.builder().customer(anna).items(laptop).delivery(new ExpressDelivery()));

        assertThat(orders.find(order.id())).contains(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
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

        cancelOrder.cancel(order.id());

        assertThat(notifier.events).containsExactly(
                "placed ORD-1", "paid ORD-1", "cancelled ORD-1 refund 64990.00 руб.");
    }
}
