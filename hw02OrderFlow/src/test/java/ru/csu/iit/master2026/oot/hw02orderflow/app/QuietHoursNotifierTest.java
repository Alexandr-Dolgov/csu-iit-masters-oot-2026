package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class QuietHoursNotifierTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void днём_уведомление_уходит_сразу() {
        RecordingNotifier inner = new RecordingNotifier();
        Clock clock = TestClocks.DEC_10; // 10:00 — день
        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);

        assertThat(inner.events).containsExactly("placed ORD-1");
    }

    @Test
    void ночью_уведомление_копится() {
        RecordingNotifier inner = new RecordingNotifier();
        Clock clock = TestClocks.at("2026-12-10T23:00:00+05:00"); // 23:00 — тихие часы
        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);

        assertThat(inner.events).isEmpty();
    }

    @Test
    void orderCancelled_уходит_даже_ночью() {
        RecordingNotifier inner = new RecordingNotifier();
        Clock clock = TestClocks.at("2026-12-10T23:00:00+05:00");
        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderCancelled(order, rubles(2490));

        assertThat(inner.events).containsExactly("cancelled ORD-1 refund 2490.00 руб.");
    }



    @Test
    void flush_отправляет_накопленное() {
        RecordingNotifier inner = new RecordingNotifier();
        Clock clock = TestClocks.at("2026-12-10T23:00:00+05:00");
        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);

        Order order = Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(order);
        assertThat(inner.events).isEmpty();

        notifier.flush();
        assertThat(inner.events).containsExactly("placed ORD-1");
    }
}