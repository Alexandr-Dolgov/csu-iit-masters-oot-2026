package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CachingOrderHistoryTest {

    private static final ZoneOffset ZONE = ZoneOffset.ofHours(5);

    private static Clock fixed(String iso) {
        return Clock.fixed(Instant.parse(iso), ZONE);
    }

    private static Order sampleOrder(String id) {
        Customer anna = new Customer(
                new CustomerId("c-1"),
                "Анна",
                new Email("anna@example.ru"),
                "+79000000001"
        );
        return Order.builder()
                .customer(anna)
                .item("Чайник", 1, Money.rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId(id));
    }

    @Test
    void кэширует_по_ttl_и_сбрасывает_отсчёт_после_истечения() {
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<List<Order>> backing = new AtomicReference<>(List.of(sampleOrder("ORD-1")));
        AtomicReference<Clock> clockRef = new AtomicReference<>(fixed("2026-12-10T10:00:00+05:00"));

        Clock proxyClock = new Clock() {

            @Override
            public ZoneOffset getZone() { return ZONE; }

            @Override
            public Clock withZone(java.time.ZoneId zone) { return this; }

            @Override
            public Instant instant() { return clockRef.get().instant(); }
        };

        CachingOrderHistory cache = new CachingOrderHistory(
                () -> {
                    calls.incrementAndGet();
                    return backing.get();
                },
                proxyClock,
                Duration.ofMinutes(1)
        );

        // 10:00:00 - первый вызов в inner
        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-1"));
        assertThat(calls).hasValue(1);

        // 10:00:59 - из кэша, даже если backing изменился
        backing.set(List.of(sampleOrder("ORD-2")));
        clockRef.set(fixed("2026-12-10T10:00:59+05:00"));
        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-1"));
        assertThat(calls).hasValue(1);

        // 10:01:00 - TTL истёк, снова inner, отсчёт заново
        clockRef.set(fixed("2026-12-10T10:01:00+05:00"));
        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-2"));
        assertThat(calls).hasValue(2);

        // 10:01:59 - новый TTL ещё действует
        backing.set(List.of(sampleOrder("ORD-3")));
        clockRef.set(fixed("2026-12-10T10:01:59+05:00"));
        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-2"));
        assertThat(calls).hasValue(2);
    }

    @Test
    void invalidate_принудительно_обновляет_кэш() {
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<List<Order>> backing = new AtomicReference<>(List.of(sampleOrder("ORD-1")));
        Clock clock = fixed("2026-12-10T10:00:00+05:00");

        CachingOrderHistory cache = new CachingOrderHistory(
                () -> {
                    calls.incrementAndGet();
                    return backing.get();
                },
                clock,
                Duration.ofMinutes(10)
        );

        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-1"));
        backing.set(List.of(sampleOrder("ORD-2")));

        cache.invalidate();

        assertThat(cache.findAll()).extracting(Order::id).containsExactly(new OrderId("ORD-2"));
        assertThat(calls).hasValue(2);
    }

    @Test
    void нулевой_или_отрицательный_ttl_отклоняется() {
        OrderHistory empty = List::of;
        Clock clock = fixed("2026-12-10T10:00:00+05:00");

        assertThatThrownBy(() -> new CachingOrderHistory(empty, clock, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CachingOrderHistory(empty, clock, Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
