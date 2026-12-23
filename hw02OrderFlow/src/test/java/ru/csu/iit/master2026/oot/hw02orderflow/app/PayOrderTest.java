package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class PayOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> published = new ArrayList<>();
    private final PlaceOrder placeOrder = new PlaceOrder(orders, new RecordingNotifier(), TestClocks.DEC_10);
    private final PayOrder payOrder = new PayOrder(orders, published::add);

    @Test
    void оплата_публикует_order_paid() {
        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        payOrder.pay(order.id(), order.total());

        assertThat(order.status()).isEqualTo(OrderStatus.PAID);
        assertThat(published).containsExactly(new OrderPaid(order));
    }

    @Test
    void неверная_сумма_событие_не_публикует() {
        Order order = placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));

        assertThatThrownBy(() -> payOrder.pay(order.id(), rubles(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(order.status()).isEqualTo(OrderStatus.NEW);
        assertThat(published).isEmpty();
    }
}
