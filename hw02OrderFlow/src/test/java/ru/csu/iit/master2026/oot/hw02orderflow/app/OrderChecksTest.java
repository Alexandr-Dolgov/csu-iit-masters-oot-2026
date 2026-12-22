package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class OrderChecksTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), ZoneId.of("Asia/Yekaterinburg"));

    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final RecordingNotifier notifier = new RecordingNotifier();

    private Order.Builder laptopDraft(Customer customer) {
        return Order.builder()
                .customer(customer)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery());
    }

    private Customer customer(String id) {
        return new Customer(new CustomerId(id), "Клиент " + id,
                new Email(id + "@example.ru"), "+7900000000" + id.charAt(2));
    }

    @Test
    void trustedCustomerSkipsMaxTotalCheck() {
        PlaceOrder placeOrder = new PlaceOrder(orders, notifier, List.of(
                new PromoValidCheck(CLOCK),
                new TrustedCustomerCheck(Set.of(new CustomerId("c-1"))),
                new MaxTotalCheck(rubles(50_000))));

        Order order = placeOrder.place(laptopDraft(customer("c-1")));

        assertThat(order.total()).isEqualTo(rubles(65490));
        assertThat(notifier.events).containsExactly("placed ORD-1");
    }

    @Test
    void nonTrustedCustomerRejectedByMaxTotal() {
        PlaceOrder placeOrder = new PlaceOrder(orders, notifier, List.of(
                new PromoValidCheck(CLOCK),
                new TrustedCustomerCheck(Set.of(new CustomerId("c-1"))),
                new MaxTotalCheck(rubles(50_000))));

        assertThatThrownBy(() -> placeOrder.place(laptopDraft(customer("c-2"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Сумма 65490.00 руб. больше лимита 50000.00 руб.");
    }

    @Test
    void expiredPromoRejected() {
        Clock jan1 = Clock.fixed(Instant.parse("2027-01-01T10:00:00+05:00"),
                ZoneId.of("Asia/Yekaterinburg"));
        PlaceOrder placeOrder = new PlaceOrder(orders, notifier, List.of(
                new PromoValidCheck(jan1),
                new TrustedCustomerCheck(Set.of()),
                new MaxTotalCheck(rubles(1_000_000))));

        Order.Builder draft = Order.builder()
                .customer(customer("c-1"))
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery())
                .promo(Promo.NEWYEAR15);

        assertThatThrownBy(() -> placeOrder.place(draft))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Промокод");

    }
}
