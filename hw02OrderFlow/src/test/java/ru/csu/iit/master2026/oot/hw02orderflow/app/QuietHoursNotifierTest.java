package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class QuietHoursNotifierTest {

    private Clock clockAt(String time) {
        return Clock.fixed(Instant.parse(time), ZoneId.of("Asia/Yekaterinburg"));
    }

    private Order order() {
        return Order.builder().customer(new Customer(
                        new CustomerId("c-1"),
                        "Анна",
                        new Email("anna@example.ru"),
                        "+79000000001"))
                .item("Кружка", 1, Money.rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void sendsImmediatelyDuringDay() {
        var inner = new RecordingNotifier();
        var notifier = new QuietHoursNotifier(inner, clockAt("2026-12-10T05:00:00Z"));

        notifier.orderPlaced(order());
        assertThat(inner.events).containsExactly("placed ORD-1");
    }

    @Test
    void queuesNotificationsAtNight() {
        var inner = new RecordingNotifier();
        var notifier = new QuietHoursNotifier(inner, clockAt("2026-12-10T18:00:00Z"));

        Order order = order();

        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);

        assertThat(inner.events).isEmpty();
        notifier.flush();
        assertThat(inner.events).containsExactly("placed ORD-1", "paid ORD-1", "shipped ORD-1");
    }

    @Test
    void cancellationIsImmediateAtNight() {
        var inner = new RecordingNotifier();
        var notifier = new QuietHoursNotifier(inner, clockAt("2026-12-10T18:00:00Z"));

        notifier.orderCancelled(order(), Money.rubles(350));
        assertThat(inner.events).containsExactly("cancelled ORD-1 refund 350.00 руб.");
    }

    @Test
    void quietHoursStartAt22() {
        var inner = new RecordingNotifier();
        var notifier = new QuietHoursNotifier(inner, clockAt("2026-12-10T17:00:00Z"));

        notifier.orderPlaced(order());
        assertThat(inner.events).isEmpty();
    }

    @Test
    void quietHoursEndAt9() {
        var inner = new RecordingNotifier();
        var notifier = new QuietHoursNotifier(inner, clockAt("2026-12-10T04:00:00Z"));

        notifier.orderPlaced(order());
        assertThat(inner.events).containsExactly("placed ORD-1");
    }
}