package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderCheckChainTest {
    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final Customer boris = new Customer(new CustomerId("c-2"), "Борис",
            new Email("boris@example.ru"), "+79000000002");
    private final OrderRepository orders = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder placeOrder = new PlaceOrder(orders, notifier, List.of(
            new PromoValidCheck(TestClocks.JAN_1),
            new TrustedCustomerCheck(Set.of(anna.id())),
            new MaxTotalCheck(rubles(50000))));

    private Order.Builder laptop(Customer customer) {
        return Order.builder().customer(customer).item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery());
    }

    @Test
    void доверенный_клиент_может_превысить_лимит() {
        Order order = placeOrder.place(laptop(anna));

        assertThat(orders.findAll()).containsExactly(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void заказ_сверх_лимита_не_сохраняется_и_уведомления_нет() {
        assertThatThrownBy(() -> placeOrder.place(laptop(boris)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Сумма 65490.00 руб. больше лимита 50000.00 руб.");
        assertThat(orders.findAll()).isEmpty();
        assertThat(notifier.events).isEmpty();
    }

    @Test
    void доверенный_клиент_не_может_использовать_просроченный_промокод() {
        assertThatThrownBy(() -> placeOrder.place(laptop(anna).promo(Promo.NEWYEAR15)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Промокод NEWYEAR15 истёк");
        assertThat(orders.findAll()).isEmpty();
        assertThat(notifier.events).isEmpty();
    }

    @Test
    void сумма_ровно_на_границе_лимита_разрешена() {
        Order order = placeOrder.place(Order.builder().customer(boris)
                .item("Ноутбук", 1, rubles(49500)).delivery(new ExpressDelivery()));

        assertThat(order.total()).isEqualTo(rubles(50000));
        assertThat(orders.findAll()).containsExactly(order);
    }
}
