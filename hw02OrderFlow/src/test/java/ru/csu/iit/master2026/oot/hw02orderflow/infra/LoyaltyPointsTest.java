package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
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

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final Customer boris = new Customer(new CustomerId("c-2"), "Борис",
            new Email("boris@example.ru"), "+79000000002");
    private final TestClock clock = new TestClock();
    private final LoyaltyPoints points = new LoyaltyPoints(clock);

    @Test
    void без_начислений_баланс_нулевой() {
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
    }

    @Test
    void один_процент_итоговой_суммы_с_доставкой() {
        Order order = Order.builder()
                .customer(anna).item("Ноутбук", 1, rubles(64990))
                .delivery(new ExpressDelivery()).build(new OrderId("ORD-1"));
        ship(order);

        assertThat(points.balance(anna.id())).isEqualTo(new Money(65_490));
    }

    @Test
    void начисления_суммируются_отдельно_для_каждого_клиента() {
        ship(purchase("ORD-1", anna, 1000));
        ship(purchase("ORD-2", anna, 350));
        ship(purchase("ORD-3", boris, 2000));

        assertThat(points.balance(new CustomerId("c-1"))).isEqualTo(new Money(1350));
        assertThat(points.balance(boris.id())).isEqualTo(rubles(20));
    }

    @Test
    void баллы_сгорают_в_полночь_через_365_дней_по_Челябинску() {
        ship(purchase("ORD-1", anna, 1000));

        clock.set("2027-12-09T23:59:59+05:00");
        assertThat(points.balance(anna.id())).isEqualTo(rubles(10));
        clock.set("2027-12-10T00:00:00+05:00");
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
    }

    @Test
    void каждое_начисление_имеет_свой_срок() {
        ship(purchase("ORD-1", anna, 1000));
        clock.set("2026-12-20T10:00:00+05:00");
        ship(purchase("ORD-2", anna, 2000));

        clock.set("2027-12-10T10:00:00+05:00");
        assertThat(points.balance(anna.id())).isEqualTo(rubles(20));
    }

    @Test
    void високосный_год_не_продлевает_срок_до_366_дней() {
        clock.set("2028-01-01T10:00:00+05:00");
        ship(purchase("ORD-1", anna, 1000));

        clock.set("2028-12-31T10:00:00+05:00");
        assertThat(points.balance(anna.id())).isEqualTo(Money.ZERO);
    }

    private Order purchase(String id, Customer customer, long price) {
        return Order.builder().customer(customer).item("Книга", 1, rubles(price))
                .delivery(new Pickup()).build(new OrderId(id));
    }

    private void ship(Order order) {
        order.pay();
        order.ship();
        points.onOrderShipped(new OrderShipped(order));
    }

    private static final class TestClock extends Clock {
        private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");
        private Clock fixed = Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), ZONE);

        void set(String moment) {
            fixed = Clock.fixed(Instant.parse(moment), ZONE);
        }

        @Override
        public ZoneId getZone() {
            return ZONE;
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
