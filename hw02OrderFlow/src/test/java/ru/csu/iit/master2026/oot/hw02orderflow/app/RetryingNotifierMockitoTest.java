package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

public class RetryingNotifierMockitoTest {
    private final Notifier notifier = mock(Notifier.class);
    private final RetryingNotifier retryingNotifier = new RetryingNotifier(notifier, 3);
    private final Order order = mock(Order.class);

    @Test
    void успешное_уведомление_не_повторяется() {
        retryingNotifier.orderPaid(order);
        verify(notifier).orderPaid(order);
    }

    @Test
    void уведомление_успешно_со_второй_попытки() {
        doThrow(NotificationFailedException.class)
                .doNothing()
                .when(notifier)
                .orderPaid(order);
        retryingNotifier.orderPaid(order);
        verify(notifier, times(2)).orderPaid(order);
    }

    @Test
    void исключение_пробрасывается_после_исчерпания_попыток() {
        doThrow(NotificationFailedException.class)
                .when(notifier)
                .orderPaid(order);
        assertThatThrownBy(() -> retryingNotifier.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class);
        verify(notifier, times(3)).orderPaid(order);
    }

    @Test
    void другие_исключения_не_вызывают_повторных_попыток() {
        doThrow(IllegalStateException.class)
                .when(notifier)
                .orderPaid(order);
        assertThatThrownBy(() -> retryingNotifier.orderPaid(order))
                .isInstanceOf(IllegalStateException.class);
        verify(notifier).orderPaid(order);
    }
}
