package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderCheckTest {

    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();
    private final PlaceOrder place = new PlaceOrder(orders, notifier, List.of(
            new PromoValidCheck(TestClocks.JAN_1),
            new TrustedCustomerCheck(Set.of(new CustomerId("trusted"))),
            new MaxTotalCheck(rubles(50000))));

    private Order.Builder draft(String id, long price) {
        var customer = new Customer(new CustomerId(id), "Анна", new Email("a@example.ru"), "+79000000001");
        return Order.builder().customer(customer).item("Ноутбук", 1, rubles(price)).delivery(new ExpressDelivery());
    }

    @Test
    void acceptsLimitAndChecksNextOrderAgain() {
        var order = place.place(draft("regular", 49500));
        assertThatIllegalArgumentException().isThrownBy(() -> place.place(draft("regular", 64990)))
                .withMessage("Сумма 65490.00 руб. больше лимита 50000.00 руб.");
        assertThat(orders.findAll()).containsExactly(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void trustedCustomerSkipsLimitButNotPromo() {
        var order = place.place(draft("trusted", 64990));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> place.place(draft("trusted", 64990).promo(Promo.NEWYEAR15)))
                .withMessage("Промокод NEWYEAR15 истёк");
        assertThat(orders.findAll()).containsExactly(order);
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void emptyChainAcceptsWithoutCheckingPromo() {
        new PlaceOrder(orders, notifier, List.of()).place(draft("regular", 64990).promo(Promo.NEWYEAR15));
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }
}
