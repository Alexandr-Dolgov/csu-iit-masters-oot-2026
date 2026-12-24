package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class FallbackNotifierTest {

    private static final ZoneId ZONA = ZoneId.of("Asia/Yekaterinburg");

    private Order sampleOrder() {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("a@b.ru"), "+79000000001"))
                .item("Test", 1, Money.rubles(100))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void testThreeFailuresAndFallbackToSecond() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        RecordingNotifier channel1 = new RecordingNotifier() {
            @Override public void orderPlaced(Order o) { throw new NotificationFailedException("Fail 1"); }
        };
        RecordingNotifier channel2 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        // 3 failures on channel1, successfully handled by channel2
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);

        assertEquals(3, channel2.events.size());
    }

    @Test
    void testChannelBlockedForOneMinuteAndSkippedAt59Seconds() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        AtomicInteger channel1Calls = new AtomicInteger(0);
        Notifier channel1 = new Notifier() {
            @Override public void orderPlaced(Order o) {
                channel1Calls.incrementAndGet();
                throw new NotificationFailedException("Fail");
            }
            @Override public void orderPaid(Order o) {}
            @Override public void orderShipped(Order o) {}
            @Override public void orderCancelled(Order o, Money refund) {}
        };
        RecordingNotifier channel2 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        // 3 failures triggers blocking
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);

        assertEquals(3, channel1Calls.get());

        // At +59s, channel1 should still be blocked and skipped (channel1 calls count must remain 3, channel2 gets 4th call)
        clock.setInstant(Instant.parse("2026-12-10T10:00:59Z"));
        fallback.orderPlaced(order);

        assertEquals(3, channel1Calls.get());
        assertEquals(4, channel2.events.size());
    }

    @Test
    void testChannelRetriedExactlyAt60Seconds() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        AtomicInteger channel1Calls = new AtomicInteger(0);
        Notifier channel1 = new Notifier() {
            @Override public void orderPlaced(Order o) {
                channel1Calls.incrementAndGet();
                if (channel1Calls.get() <= 3) {
                    throw new NotificationFailedException("Fail");
                }
                // success on subsequent calls after unblocking
            }
            @Override public void orderPaid(Order o) {}
            @Override public void orderShipped(Order o) {}
            @Override public void orderCancelled(Order o, Money refund) {}
        };
        RecordingNotifier channel2 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        // 3 failures at 10:00:00 (channel1 calls: 1, 2, 3)
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);
        fallback.orderPlaced(order);
        assertEquals(3, channel1Calls.get());

        // Advance to exactly +60s (10:01:00)
        clock.setInstant(Instant.parse("2026-12-10T10:01:00Z"));

        // Now channel1 is retried and succeeds (channel1 calls becomes 4)
        fallback.orderPlaced(order);

        assertEquals(4, channel1Calls.get());
        // channel2 should have received 3 calls during the initial failures, but 4th call succeeded on channel1
        assertEquals(3, channel2.events.size());
    }

    @Test
    void testSuccessResetsFailureCounter() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        AtomicInteger channel1Calls = new AtomicInteger(0);
        Notifier channel1 = new Notifier() {
            @Override public void orderPlaced(Order o) {
                int callNum = channel1Calls.incrementAndGet();
                if (callNum == 1 || callNum == 2 || callNum == 4 || callNum == 5 || callNum == 6) {
                    throw new NotificationFailedException("Fail");
                }
                // call 3 succeeds and resets counter
            }
            @Override public void orderPaid(Order o) {}
            @Override public void orderShipped(Order o) {}
            @Override public void orderCancelled(Order o, Money refund) {}
        };
        RecordingNotifier channel2 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        for (int i = 0; i < 7; i++) {
            fallback.orderPlaced(order);
        }

        assertEquals(6, channel1Calls.get());
        assertEquals(6, channel2.events.size());
    }

    @Test
    void testNonNotificationFailedExceptionThrownImmediately() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        RecordingNotifier channel1 = new RecordingNotifier() {
            @Override public void orderPlaced(Order o) { throw new IllegalStateException("Unexpected error"); }
        };
        RecordingNotifier channel2 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        assertThrows(IllegalStateException.class, () -> fallback.orderPlaced(order));
        assertEquals(0, channel2.events.size()); // channel2 not called because exception was immediate
    }

    @Test
    void testAllChannelsFailThrowsNotificationFailedException() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        Notifier channel1 = new Notifier() {
            @Override public void orderPlaced(Order o) { throw new NotificationFailedException("Fail 1"); }
            @Override public void orderPaid(Order o) { throw new NotificationFailedException("Fail 1"); }
            @Override public void orderShipped(Order o) { throw new NotificationFailedException("Fail 1"); }
            @Override public void orderCancelled(Order o, Money refund) { throw new NotificationFailedException("Fail 1"); }
        };
        Notifier channel2 = new Notifier() {
            @Override public void orderPlaced(Order o) { throw new NotificationFailedException("Fail 2"); }
            @Override public void orderPaid(Order o) { throw new NotificationFailedException("Fail 2"); }
            @Override public void orderShipped(Order o) { throw new NotificationFailedException("Fail 2"); }
            @Override public void orderCancelled(Order o, Money refund) { throw new NotificationFailedException("Fail 2"); }
        };

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2), clock);
        Order order = sampleOrder();

        assertThrows(NotificationFailedException.class, () -> fallback.orderPlaced(order));
    }

    @Test
    void testIndependentCountersForDifferentChannels() {
        TestClock clock = new TestClock(Instant.parse("2026-12-10T10:00:00Z"), ZONA);
        
        AtomicInteger c1Calls = new AtomicInteger(0);
        Notifier channel1 = new Notifier() {
            @Override public void orderPlaced(Order o) {
                c1Calls.incrementAndGet();
                throw new NotificationFailedException("C1 fail");
            }
            @Override public void orderPaid(Order o) {}
            @Override public void orderShipped(Order o) {}
            @Override public void orderCancelled(Order o, Money refund) {}
        };

        RecordingNotifier channel2 = new RecordingNotifier() {
            int localCalls = 0;
            @Override public void orderPlaced(Order o) {
                localCalls++;
                if (localCalls == 1 || localCalls == 2) {
                    throw new NotificationFailedException("C2 fail");
                }
                // success on 3rd call to channel2
                super.orderPlaced(o);
            }
        };

        RecordingNotifier channel3 = new RecordingNotifier();

        FallbackNotifier fallback = new FallbackNotifier(List.of(channel1, channel2, channel3), clock);
        Order order = sampleOrder();

        // 1st call: channel1 fails (1), channel2 fails (1), channel3 succeeds
        fallback.orderPlaced(order);
        // 2nd call: channel1 fails (2), channel2 fails (2), channel3 succeeds
        fallback.orderPlaced(order);
        // 3rd call: channel1 fails (3), channel2 succeeds (3rd call to channel2 succeeds and resets channel2 counter)!
        fallback.orderPlaced(order);

        // Verify channel1 reached 3 failures (and is now blocked), while channel2 successfully delivered on its 3rd attempt
        assertEquals(3, c1Calls.get());
        assertEquals(2, channel3.events.size());
        assertEquals(1, channel2.events.size());
    }

    // Helper mutable clock for testing without Thread.sleep
    private static class TestClock extends Clock {
        private Instant instant;
        private final ZoneId zone;

        public TestClock(Instant instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        public void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new TestClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
