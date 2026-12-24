package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class ThrottlingNotifierTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    private static Order order(String customerId) {
        Customer customer = new Customer(new CustomerId(customerId), "Анна",
                new Email("a@b.ru"), "+79000000001");
        return Order.builder()
                .customer(customer)
                .item("Товар", 1, rubles(3490))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    private static Notifier spy(List<String> sent) {
        return new Notifier() {
            @Override public void orderPlaced(Order o) { sent.add("placed"); }
            @Override public void orderPaid(Order o) { sent.add("paid"); }
            @Override public void orderShipped(Order o) { sent.add("shipped"); }
            @Override public void orderCancelled(Order o, Money r) { sent.add("cancelled"); }
        };
    }

    @Test
    void пример_из_условия_perHour_2() {
        List<String> sent = new ArrayList<>();
        MutableClock clock = new MutableClock(
                Instant.parse("2026-12-10T10:00:00+05:00"), ZONE);
        ThrottlingNotifier notifier = new ThrottlingNotifier(spy(sent), clock, 2);
        Order o = order("c-1");

        clock.set(Instant.parse("2026-12-10T10:00:00+05:00"));
        notifier.orderPlaced(o);                 // отправлено
        clock.set(Instant.parse("2026-12-10T10:30:00+05:00"));
        notifier.orderPaid(o);                   // отправлено
        clock.set(Instant.parse("2026-12-10T10:45:00+05:00"));
        notifier.orderShipped(o);                // пропущено
        clock.set(Instant.parse("2026-12-10T11:00:00+05:00"));
        notifier.orderCancelled(o, Money.ZERO);  // отправлено (10:00 вне окна)
        clock.set(Instant.parse("2026-12-10T11:10:00+05:00"));
        notifier.orderPaid(o);                   // пропущено

        assertThat(sent).containsExactly("placed", "paid", "cancelled");
        assertThat(notifier.dropped()).isEqualTo(2);
    }

    @Test
    void orderCancelled_всегда_передаётся_и_учитывается() {
        List<String> sent = new ArrayList<>();
        MutableClock clock = new MutableClock(
                Instant.parse("2026-12-10T10:00:00+05:00"), ZONE);
        ThrottlingNotifier notifier = new ThrottlingNotifier(spy(sent), clock, 1);
        Order o = order("c-1");

        notifier.orderCancelled(o, Money.ZERO);  // отправлено, лимит 1 исчерпан
        notifier.orderPlaced(o);                 // пропущено

        assertThat(sent).containsExactly("cancelled");
        assertThat(notifier.dropped()).isEqualTo(1);
    }

    @Test
    void perHour_меньше_единицы_исключение() {
        List<String> sent = new ArrayList<>();
        assertThatThrownBy(() -> new ThrottlingNotifier(spy(sent),
                Clock.systemDefaultZone(), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}