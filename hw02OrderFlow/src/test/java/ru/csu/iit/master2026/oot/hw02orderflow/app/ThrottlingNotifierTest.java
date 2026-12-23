package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

class ThrottlingNotifierTest {

    private final RecordingNotifier inner = new RecordingNotifier();

    private final Customer anna = new Customer(
            new CustomerId("c-1"),
            "Анна",
            new Email("anna@example.ru"),
            "+79000000001"
    );

    private final Customer boris = new Customer(
            new CustomerId("c-2"),
            "Борис",
            new Email("boris@example.ru"),
            "+79000000002"
    );

    private final Order order = createOrder(anna, "ORD-1");

    @Test
    void уведомления_сверх_лимита_отбрасываются() {
        ThrottlingNotifier notifier = new ThrottlingNotifier(inner, TestClocks.DEC_10, 2);

        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);

        assertThat(inner.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1"
        );
        assertThat(notifier.dropped()).isEqualTo(1);
    }

    @Test
    void отмена_отправляется_даже_при_превышении_лимита() {
        ThrottlingNotifier notifier = new ThrottlingNotifier(inner, TestClocks.DEC_10, 1);

        notifier.orderPlaced(order);
        notifier.orderCancelled(order, Money.ZERO);

        assertThat(inner.events).containsExactly(
                "placed ORD-1",
                "cancelled ORD-1 refund 0.00 руб."
        );
        assertThat(notifier.dropped()).isZero();
    }

    @Test
    void отмена_учитывается_в_лимите() {
        ThrottlingNotifier notifier = new ThrottlingNotifier(inner, TestClocks.DEC_10, 1);

        Order secondOrder = createOrder(anna, "ORD-2");

        notifier.orderCancelled(order, Money.ZERO);
        notifier.orderPlaced(secondOrder);

        assertThat(inner.events).containsExactly(
                "cancelled ORD-1 refund 0.00 руб."
        );
        assertThat(notifier.dropped()).isEqualTo(1);
    }

    @Test
    void лимит_индивидуален_для_каждого_клиента() {
        ThrottlingNotifier notifier = new ThrottlingNotifier(inner, TestClocks.DEC_10, 1);

        Order borisOrder = createOrder(boris, "ORD-2");

        notifier.orderPlaced(order);
        notifier.orderPaid(order);

        notifier.orderPlaced(borisOrder);

        assertThat(inner.events).containsExactly(
                "placed ORD-1",
                "placed ORD-2"
        );
        assertThat(notifier.dropped()).isEqualTo(1);
    }

    @Test
    void лимит_учитывает_только_последний_час() {
        Clock clock = spy(TestClocks.DEC_10);
        ThrottlingNotifier notifier = new ThrottlingNotifier(inner, clock, 2);

        setTime(clock, "10:00");
        notifier.orderPlaced(order);

        setTime(clock, "10:30");
        notifier.orderPaid(order);

        setTime(clock, "10:45");
        notifier.orderShipped(order);

        assertThat(notifier.dropped()).isEqualTo(1);

        setTime(clock, "11:00");
        notifier.orderShipped(order);

        setTime(clock, "11:10");
        notifier.orderPaid(order);

        assertThat(inner.events).containsExactly(
                "placed ORD-1",
                "paid ORD-1",
                "shipped ORD-1"
        );
        assertThat(notifier.dropped()).isEqualTo(2);
    }

    @Test
    void лимит_должен_быть_положительным() {
        assertThatThrownBy(() ->
                new ThrottlingNotifier(inner, TestClocks.DEC_10, 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() ->
                new ThrottlingNotifier(inner, TestClocks.DEC_10, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private Order createOrder(Customer customer, String id) {
        return Order.builder()
                .customer(customer)
                .item("Чайник", 1, Money.rubles(2990))
                .delivery(new Pickup())
                .build(new OrderId(id));
    }

    private void setTime(Clock clock, String time) {
        Clock fixedClock = TestClocks.at("2026-12-10T" + time + ":00+05:00");
        doReturn(fixedClock.instant()).when(clock).instant();
    }
}