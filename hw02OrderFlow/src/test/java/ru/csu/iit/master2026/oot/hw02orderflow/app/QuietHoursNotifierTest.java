package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class QuietHoursNotifierTest {

    @Mock
    private Notifier inner;

    @Test
    void днём_уведомления_отправляются_сразу() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);
        Order order = mock(Order.class);

        notifier.orderPlaced(order);

        verify(inner).orderPlaced(order);
    }

    @Test
    void ночью_уведомление_попадает_в_очередь() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T23:00:00Z"), ZoneOffset.UTC);

        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);
        Order order = mock(Order.class);

        notifier.orderPlaced(order);

        verifyNoInteractions(inner);

        notifier.flush();

        verify(inner).orderPlaced(order);
    }

    @Test
    void отмена_заказа_отправляется_даже_ночью() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T12:00:00Z"), ZoneOffset.UTC);

        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);
        Order order = mock(Order.class);

        notifier.orderCancelled(order, Money.ZERO);

        verify(inner).orderCancelled(order, Money.ZERO);
    }

    @Test
    void flush_отправляет_уведомления_по_порядку() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-22T23:00:00Z"), ZoneOffset.UTC);

        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);
        Order order = mock(Order.class);

        notifier.orderPlaced(order);
        notifier.orderPaid(order);
        notifier.orderShipped(order);

        verifyNoInteractions(inner);

        notifier.flush();

        InOrder inOrder = inOrder(inner);

        inOrder.verify(inner).orderPlaced(order);
        inOrder.verify(inner).orderPaid(order);
        inOrder.verify(inner).orderShipped(order);
    }

    @Test
    void после_окончания_тихих_часов_очередь_отправляется_автоматически() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T23:00:00Z"), ZoneOffset.UTC);

        QuietHoursNotifier notifier = new QuietHoursNotifier(inner, clock);

        Order first = mock(Order.class);
        Order second = mock(Order.class);

        notifier.orderPlaced(first);

        verifyNoInteractions(inner);

        clock.setInstant(Instant.parse("2026-12-23T09:00:00Z"));

        notifier.orderPaid(second);

        InOrder inOrder = inOrder(inner);

        inOrder.verify(inner).orderPlaced(first);
        inOrder.verify(inner).orderPaid(second);
    }

    private static class MutableClock extends Clock {
        private Instant instant;
        private  final ZoneId zone;

        MutableClock(Instant instant, ZoneId zone) {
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
