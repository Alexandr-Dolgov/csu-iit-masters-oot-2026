
package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class ReturnOrderTest {

    private final InMemoryOrderRepository repository =
            new InMemoryOrderRepository();

    private final RecordingNotifier notifier = new RecordingNotifier();

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private final PlaceOrder placeOrder =
            new PlaceOrder(repository, notifier);

    private final PayOrder payOrder =
            new PayOrder(repository, notifier);

    private final ShipOrder shipOrder =
            new ShipOrder(repository, notifier);

    private final ReturnOrder returnOrder =
            new ReturnOrder(repository, notifier);

    private Order createShippedOrder() {
        Order order = placeOrder.place(
                Order.builder()
                        .customer(anna)
                        .item("Ноутбук", 1, rubles(64990))
                        .delivery(new CourierDelivery())
        );

        // Оплачиваем ровно полную сумму заказа
        payOrder.pay(order.id(), rubles(64990));

        shipOrder.ship(order.id());

        return order;
    }

    @Test
    void возврат_отправленного_заказа_сохраняет_статус_и_возвращает_полную_сумму() {
        Order order = createShippedOrder();

        returnOrder.returnOrder(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);

        assertThat(order.status().paid()).isFalse();

        assertThat(repository.find(order.id()))
                .contains(order);

        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1",
                "shipped ORD-1",
                "cancelled ORD-1 refund 64990.00 руб."
        );
    }

    @Test
    void возврат_нового_заказа_запрещён_без_уведомления() {
        Order order = placeOrder.place(
                Order.builder()
                        .customer(anna)
                        .item("Ноутбук", 1, rubles(64990))
                        .delivery(new CourierDelivery())
        );

        assertThatThrownBy(() -> returnOrder.returnOrder(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.NEW);

        assertThat(notifier.events).containsExactly(
                "placed ORD-1"
        );
    }

    @Test
    void возврат_оплаченного_но_не_отправленного_заказа_запрещён() {
        Order order = placeOrder.place(
                Order.builder()
                        .customer(anna)
                        .item("Ноутбук", 1, rubles(64990))
                        .delivery(new CourierDelivery())
        );

        // Сумма оплаты должна совпадать с суммой заказа
        payOrder.pay(order.id(), rubles(64990));

        assertThatThrownBy(() -> returnOrder.returnOrder(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);

        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1"
        );
    }

    @Test
    void повторный_возврат_запрещён_без_повторного_уведомления() {
        Order order = createShippedOrder();

        returnOrder.returnOrder(order.id());

        assertThatThrownBy(() -> returnOrder.returnOrder(order.id()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.RETURNED);

        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1",
                "shipped ORD-1",
                "cancelled ORD-1 refund 64990.00 руб."
        );
    }

    @Test
    void возврат_несуществующего_заказа_выбрасывает_исключение() {
        OrderId unknownId = new OrderId("UNKNOWN");

        assertThatThrownBy(() -> returnOrder.returnOrder(unknownId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Заказ не найден");

        assertThat(notifier.events).isEmpty();
    }
}
