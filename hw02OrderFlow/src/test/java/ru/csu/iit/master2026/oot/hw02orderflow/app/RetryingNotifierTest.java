package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import static org.junit.jupiter.api.Assertions.*;

class RetryingNotifierTest {

    private static Order order() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        return Order.builder()
                .customer(anna)
                .item("Чайник", 1, Money.rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void retriesUntilSuccess() {
        int[] calls = {0};
        Notifier failing = new Notifier() {
            public void orderPlaced(Order o) {
                calls[0]++;
                if (calls[0] < 3) throw new NotificationFailedException("fail " + calls[0]);
            }
            public void orderPaid(Order o) {}
            public void orderShipped(Order o) {}
            public void orderCancelled(Order o, Money r) {}
        };
        new RetryingNotifier(failing, 3).orderPlaced(order());
        assertEquals(3, calls[0]);
    }

    @Test
    void doesNotRetryOtherExceptions() {
        int[] calls = {0};
        Notifier failing = new Notifier() {
            public void orderPlaced(Order o) {
                calls[0]++;
                throw new IllegalStateException("boom");
            }
            public void orderPaid(Order o) {}
            public void orderShipped(Order o) {}
            public void orderCancelled(Order o, Money r) {}
        };
        assertThrows(IllegalStateException.class,
                () -> new RetryingNotifier(failing, 3).orderPlaced(order()));
        assertEquals(1, calls[0]);
    }

    @Test
    void throwsAfterAllAttempts() {
        int[] calls = {0};
        Notifier failing = new Notifier() {
            public void orderPlaced(Order o) {
                calls[0]++;
                throw new NotificationFailedException("fail");
            }
            public void orderPaid(Order o) {}
            public void orderShipped(Order o) {}
            public void orderCancelled(Order o, Money r) {}
        };
        NotificationFailedException ex = assertThrows(NotificationFailedException.class,
                () -> new RetryingNotifier(failing, 3).orderPlaced(order()));
        assertEquals("fail", ex.getMessage());
        assertEquals(3, calls[0]);
    }

    @Test
    void rejectsZeroAttempts() {
        assertThrows(IllegalArgumentException.class,
                () -> new RetryingNotifier(new RecordingNotifier(), 0));
    }

    @Test
    void rejectsNegativeAttempts() {
        assertThrows(IllegalArgumentException.class,
                () -> new RetryingNotifier(new RecordingNotifier(), -1));
    }
}