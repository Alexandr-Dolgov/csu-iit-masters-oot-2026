package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class CachingOrderHistoryTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");
    private static final Instant T0 = Instant.parse("2026-12-10T05:00:00Z");

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, rubles(350))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    @Test
    void внутри_ttl_inner_не_вызывается() {
        MutableClock clock = new MutableClock(T0, ZONE);
        CountingHistory inner = new CountingHistory(order);
        CachingOrderHistory history = new CachingOrderHistory(inner, clock, Duration.ofMinutes(1));

        assertThat(history.findAll()).containsExactly(order);
        clock.setInstant(T0.plusSeconds(59));

        assertThat(history.findAll()).containsExactly(order);
        assertThat(inner.calls).isEqualTo(1);
    }

    @Test
    void ровно_через_ttl_снова_inner() {
        MutableClock clock = new MutableClock(T0, ZONE);
        CountingHistory inner = new CountingHistory(order);
        CachingOrderHistory history = new CachingOrderHistory(inner, clock, Duration.ofMinutes(1));

        history.findAll();
        clock.setInstant(T0.plusSeconds(60));
        history.findAll();

        assertThat(inner.calls).isEqualTo(2);
    }

    @Test
    void invalidate_забывает_кэш() {
        Clock clock = Clock.fixed(T0, ZONE);
        CountingHistory inner = new CountingHistory(order);
        CachingOrderHistory history = new CachingOrderHistory(inner, clock, Duration.ofMinutes(1));

        history.findAll();
        history.invalidate();
        history.findAll();

        assertThat(inner.calls).isEqualTo(2);
    }

    @Test
    void нулевой_и_отрицательный_ttl_запрещены() {
        Clock clock = Clock.fixed(T0, ZONE);
        OrderHistory inner = () -> List.of(order);

        assertThatThrownBy(() -> new CachingOrderHistory(inner, clock, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CachingOrderHistory(inner, clock, Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static final class CountingHistory implements OrderHistory {
        private final Order order;
        private int calls;

        private CountingHistory(Order order) {
            this.order = order;
        }

        @Override
        public List<Order> findAll() {
            calls++;
            return List.of(order);
        }
    }

    private static final class MutableClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        private MutableClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
