package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class CachingOrderHistoryMockitoTest {
    private final OrderHistory inner = mock(OrderHistory.class);
    private final Duration ttl = Duration.ofMinutes(1);

    @Test
    void кеш_обновляется_ровно_через_минуту() {
        Clock clock = mock(Clock.class);
        when(clock.instant()).thenReturn(
                TestClocks.at("2026-12-10T10:00:00+05:00").instant(),
                TestClocks.at("2026-12-10T10:00:59+05:00").instant(),
                TestClocks.at("2026-12-10T10:01:00+05:00").instant(),
                TestClocks.at("2026-12-10T10:01:01+05:00").instant());
        Order order = mock(Order.class);
        when(inner.findAll()).thenReturn(List.of()).thenReturn(List.of(order));
        CachingOrderHistory history = new CachingOrderHistory(inner, clock, ttl);

        assertThat(history.findAll()).isEmpty();
        assertThat(history.findAll()).isEmpty();
        verify(inner).findAll();
        assertThat(history.findAll()).containsExactly(order);
        assertThat(history.findAll()).containsExactly(order);
        verify(inner, times(2)).findAll();
    }

    @Test
    void после_сброса_история_запрашивается_заново() {
        CachingOrderHistory history = new CachingOrderHistory(inner, TestClocks.DEC_10, ttl);
        history.findAll();
        history.invalidate();
        history.findAll();
        verify(inner, times(2)).findAll();
    }

    @Test
    void срок_хранения_должен_быть_положительным() {
        assertThatThrownBy(() -> new CachingOrderHistory(inner, TestClocks.DEC_10, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CachingOrderHistory(inner, TestClocks.DEC_10, Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
