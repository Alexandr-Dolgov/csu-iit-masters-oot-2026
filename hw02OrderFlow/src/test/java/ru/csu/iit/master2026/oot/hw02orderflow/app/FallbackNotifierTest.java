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
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class FallbackNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Чайник", 1, rubles(2490))
            .item("Кружка", 2, rubles(350))
            .delivery(new CourierDelivery())
            .build(new OrderId("ORD-1"));

    /** Управляемые часы для тестов: никакой зависимости от системного времени. */
    private static final class MutableClock extends Clock {
        private Instant now;
        private final ZoneId zone;

        private MutableClock(String isoDateTime) {
            this.now = Instant.parse(isoDateTime);
            this.zone = TestClocks.CHELYABINSK;
        }

        void set(String isoDateTime) {
            this.now = Instant.parse(isoDateTime);
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(now, zone);
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private static Notifier failing(AtomicInteger calls, RuntimeException error) {
        return new Notifier() {
            @Override public void orderPlaced(Order o) { calls.incrementAndGet(); throw error; }
            @Override public void orderPaid(Order o) { calls.incrementAndGet(); throw error; }
            @Override public void orderShipped(Order o) { calls.incrementAndGet(); throw error; }
            @Override public void orderCancelled(Order o, Money r) { calls.incrementAndGet(); throw error; }
        };
    }

    @Test
    void пустой_список_каналов_запрещён() {
        assertThatThrownBy(() -> new FallbackNotifier(List.of(), TestClocks.DEC_10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void после_трёх_неудач_канал_выключается_на_минуту_и_снова_пробуется_через_минуту() {
        MutableClock clock = new MutableClock("2026-12-10T10:00:00+05:00");
        AtomicInteger smsCalls = new AtomicInteger();
        Notifier sms = failing(smsCalls, new NotificationFailedException("SMS недоступен"));
        RecordingNotifier email = new RecordingNotifier();
        Notifier notifier = new FallbackNotifier(List.of(sms, email), clock);

        notifier.orderPlaced(order); // 10:00:00 -> fail #1
        clock.set("2026-12-10T10:00:10+05:00");
        notifier.orderPaid(order);   // 10:00:10 -> fail #2
        clock.set("2026-12-10T10:00:20+05:00");
        notifier.orderShipped(order); // 10:00:20 -> fail #3, disabled until 10:01:20

        assertThat(smsCalls.get()).isEqualTo(3);

        clock.set("2026-12-10T10:00:30+05:00");
        notifier.orderCancelled(order, Money.ZERO); // SMS пропущен
        clock.set("2026-12-10T10:01:19+05:00");
        notifier.orderPaid(order);                  // SMS всё ещё пропущен

        assertThat(smsCalls.get()).isEqualTo(3);

        clock.set("2026-12-10T10:01:20+05:00");
        notifier.orderPaid(order);                  // ровно через минуту — SMS пробуется снова

        assertThat(smsCalls.get()).isEqualTo(4);
        assertThat(email.events).hasSize(6);
    }

    @Test
    void успех_сбрасывает_счётчик_неудач_подряд() {
        MutableClock clock = new MutableClock("2026-12-10T10:00:00+05:00");
        AtomicInteger smsCalls = new AtomicInteger();
        Notifier flakySms = new Notifier() {
            private void call() {
                int n = smsCalls.incrementAndGet();
                if (n != 3) {
                    throw new NotificationFailedException("сбой " + n);
                }
            }
            @Override public void orderPlaced(Order o) { call(); }
            @Override public void orderPaid(Order o) { call(); }
            @Override public void orderShipped(Order o) { call(); }
            @Override public void orderCancelled(Order o, Money r) { call(); }
        };
        RecordingNotifier email = new RecordingNotifier();
        Notifier notifier = new FallbackNotifier(List.of(flakySms, email), clock);

        notifier.orderPaid(order); // fail #1 -> email
        notifier.orderPaid(order); // fail #2 -> email
        notifier.orderPaid(order); // success #3 -> счётчик сброшен, email не вызывается
        notifier.orderPaid(order); // fail #1 -> email
        notifier.orderPaid(order); // fail #2 -> email
        notifier.orderPaid(order); // fail #3 -> email (выключился только сейчас)

        assertThat(smsCalls.get()).isEqualTo(6);
        assertThat(email.events).hasSize(5);
    }

    @Test
    void другое_исключение_пробрасывается_сразу_без_перехода_на_запасной_канал() {
        AtomicInteger smsCalls = new AtomicInteger();
        Notifier sms = failing(smsCalls, new IllegalStateException("баг в данных"));
        RecordingNotifier email = new RecordingNotifier();
        Notifier notifier = new FallbackNotifier(List.of(sms, email), TestClocks.DEC_10);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("баг в данных");

        assertThat(email.events).isEmpty();
    }

    @Test
    void если_все_каналы_упали_или_выключены_бросается_NotificationFailedException() {
        MutableClock clock = new MutableClock("2026-12-10T10:00:00+05:00");
        AtomicInteger calls = new AtomicInteger();
        Notifier sms = failing(calls, new NotificationFailedException("сбой"));
        Notifier notifier = new FallbackNotifier(List.of(sms), clock);

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> notifier.orderPaid(order))
                    .isInstanceOf(NotificationFailedException.class);
        }
        assertThat(calls.get()).isEqualTo(3);

        clock.set("2026-12-10T10:00:30+05:00");
        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class);
        assertThat(calls.get()).isEqualTo(3);
    }
}
