package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class CancelOrderTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final List<OrderEvent> published = new ArrayList<>();
    private final PlaceOrder placeOrder = new PlaceOrder(orders, new RecordingNotifier(), TestClocks.DEC_10);
    private final PayOrder payOrder = new PayOrder(orders, event -> {
    });
    private final CancelOrder cancelOrder = new CancelOrder(orders, published::add);

    @Test
    void отмена_оплаченного_публикует_возврат() {
        Order order = place();
        payOrder.pay(order.id(), order.total());

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(published).containsExactly(new OrderCancelled(order, rubles(650)));
    }

    @Test
    void отмена_нового_публикует_нулевой_возврат() {
        Order order = place();

        cancelOrder.cancel(order.id());

        assertThat(order.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(published).containsExactly(new OrderCancelled(order, Money.ZERO));
    }

    private Order place() {
        return placeOrder.place(Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery()));
    }
}
