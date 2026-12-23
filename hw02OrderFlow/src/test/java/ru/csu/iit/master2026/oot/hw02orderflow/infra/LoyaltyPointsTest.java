package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class LoyaltyPointsTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    private static Clock fixed(String iso) {
        return Clock.fixed(Instant.parse(iso), ZONE);
    }

    private static Order orderWithTotal(Customer customer) {
        return Order.builder()
                .customer(customer)
                .item("Товар", 1, new Money(6549000L))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void начисление_1_процента_и_сгорание_на_365_день() {
        Customer anna = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );
        Order order = orderWithTotal(anna);

        AtomicReference<Clock> clockRef = new AtomicReference<>(fixed("2026-12-10T12:00:00+05:00"));
        Clock proxyClock = new Clock() {

            @Override
            public ZoneId getZone() { return ZONE; }

            @Override
            public Clock withZone(ZoneId zone) { return this; }

            @Override
            public Instant instant() { return clockRef.get().instant(); }
        };

        LoyaltyPoints points = new LoyaltyPoints(proxyClock);
        points.onOrderShipped(new OrderShipped(order));

        // начисление
        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490L));

        // 364 дня
        clockRef.set(fixed("2027-12-09T12:00:00+05:00"));
        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490L));

        // 365 дней
        clockRef.set(fixed("2027-12-10T12:00:00+05:00"));
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
    }

    @Test
    void клиент_без_начислений_имеет_нулевой_баланс() {
        LoyaltyPoints points = new LoyaltyPoints(fixed("2026-12-10T12:00:00+05:00"));

        assertThat(points.balance(new CustomerId("unknown"))).isEqualTo(Money.ZERO);
    }
}
