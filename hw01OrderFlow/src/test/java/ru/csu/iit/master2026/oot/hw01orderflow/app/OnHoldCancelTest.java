package ru.csu.iit.master2026.oot.hw01orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw01orderflow.infra.InMemoryOrderRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class OnHoldCancelTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository repository = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder placeOrder = new PlaceOrder(repository, notifier);
    private final CancelOrder cancelOrder = new CancelOrder(repository, notifier);

    @Test
    void отмена_паузы_возвращает_деньги_только_если_заказ_был_оплачен() {
        Order unpaid = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new CourierDelivery()));
        unpaid.hold();
        Order paid = placeOrder.place(Order.builder()
                .customer(anna).item("Ноутбук", 1, rubles(64990)).delivery(new CourierDelivery()));
        paid.pay();
        paid.hold();

        cancelOrder.cancel(unpaid.id());
        cancelOrder.cancel(paid.id());

        assertThat(unpaid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(paid.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(notifier.events).containsExactly(
                "placed ORD-1",
                "placed ORD-2",
                "cancelled ORD-1 refund 0.00 руб.",
                "cancelled ORD-2 refund 64990.00 руб.");
    }

    @Test
    void оплата_на_паузе_не_меняется_и_уведомления_нет() {
        Order order = placeOrder.place(Order.builder()
                .customer(anna).item("Кружка", 1, rubles(350)).delivery(new CourierDelivery()));
        order.pay();
        order.hold();
        PayOrder payOrder = new PayOrder(repository, notifier);

        assertThatThrownBy(() -> payOrder.pay(order.id(), order.total()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(order.status()).isEqualTo(OrderStatus.ON_HOLD);
        assertThat(order.paid()).isTrue();
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }
}
