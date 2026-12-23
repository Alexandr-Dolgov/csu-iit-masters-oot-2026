package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class LoyaltyPointsTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");
    private static final Clock DEC_10 = Clock.fixed(
            Instant.parse("2026-12-10T10:00:00+05:00"), ZONE);
    private static final CustomerId ANNA = new CustomerId("c-1");
    private static final CustomerId BORIS = new CustomerId("c-2");

    @Test
    void начисляет_один_процент_за_отправленный_заказ() {
        LoyaltyPoints points = new LoyaltyPoints(DEC_10);

        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(65490))));

        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));
    }

    @Test
    void процент_округляется_как_в_Money_percent() {
        LoyaltyPoints points = new LoyaltyPoints(DEC_10);

        points.onOrderShipped(new OrderShipped(order(ANNA, new Money(5050))));

        assertThat(points.balance(ANNA)).isEqualTo(new Money(51));
    }

    @Test
    void суммирует_начисления_клиента_и_не_смешивает_клиентов() {
        LoyaltyPoints points = new LoyaltyPoints(DEC_10);

        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(10000))));
        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(20000))));
        points.onOrderShipped(new OrderShipped(order(BORIS, rubles(5000))));

        assertThat(points.balance(ANNA)).isEqualTo(rubles(300));
        assertThat(points.balance(BORIS)).isEqualTo(rubles(50));
        assertThat(points.balance(new CustomerId("c-3"))).isEqualTo(Money.ZERO);
    }

    @Test
    void баллы_действуют_по_09_12_2027_и_сгорают_10_12_2027() {
        SwitchableClock clock = new SwitchableClock("2026-12-10T10:00:00+05:00");
        LoyaltyPoints points = new LoyaltyPoints(clock);
        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(65490))));

        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));

        clock.set("2027-12-09T23:59:00+05:00");
        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));

        clock.set("2027-12-10T00:00:00+05:00");
        assertThat(points.balance(ANNA)).isEqualTo(Money.ZERO);
    }

    @Test
    void сгоревшее_начисление_не_мешает_действующему() {
        SwitchableClock clock = new SwitchableClock("2026-12-10T10:00:00+05:00");
        LoyaltyPoints points = new LoyaltyPoints(clock);
        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(10000))));

        clock.set("2027-12-10T10:00:00+05:00");
        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(1000))));

        assertThat(points.balance(ANNA)).isEqualTo(rubles(10));
    }

    @Test
    void дата_начисления_берётся_в_зоне_часов_а_не_в_UTC() {
        SwitchableClock clock = new SwitchableClock("2026-12-09T19:30:00Z");
        LoyaltyPoints points = new LoyaltyPoints(clock);
        points.onOrderShipped(new OrderShipped(order(ANNA, rubles(65490))));

        clock.set("2027-12-09T18:00:00Z");

        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));
    }

    private static Order order(CustomerId customerId, Money price) {
        return Order.builder()
                .customer(new Customer(customerId, "Клиент",
                        new Email("client@example.ru"), "+79000000001"))
                .item("Товар", 1, price)
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }

    /** Остановленные часы: время меняет только сам тест, системные часы не читаются. */
    private static final class SwitchableClock extends Clock {

        private Clock fixed;

        SwitchableClock(String isoDateTime) {
            this.fixed = Clock.fixed(Instant.parse(isoDateTime), ZONE);
        }

        void set(String isoDateTime) {
            this.fixed = Clock.fixed(Instant.parse(isoDateTime), ZONE);
        }

        @Override
        public ZoneId getZone() {
            return fixed.getZone();
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return fixed.withZone(zone);
        }

        @Override
        public Instant instant() {
            return fixed.instant();
        }
    }
}
