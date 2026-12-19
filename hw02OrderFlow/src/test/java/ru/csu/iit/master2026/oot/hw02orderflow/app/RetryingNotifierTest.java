package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class RetryingNotifierTest {

    private final Notifier inner = mock(Notifier.class);
    private final Order order = mock(Order.class);
    private final RetryingNotifier notifier = new RetryingNotifier(inner, 3);

    @Test
    void повторная_отправка_после_ошибки() {
        doThrow(new NotificationFailedException("Ошибка отправки"))
                .doNothing()
                .when(inner).orderPaid(order);

        notifier.orderPaid(order);

        verify(inner, times(2)).orderPaid(order);
    }

    @Test
    void после_исчерпания_попыток_пробрасывается_последнее_исключение() {
        NotificationFailedException lastError = new NotificationFailedException("Последняя ошибка");

        doThrow(new NotificationFailedException("Первая ошибка"))
                .doThrow(new NotificationFailedException("Вторая ошибка"))
                .doThrow(lastError)
                .when(inner).orderPaid(order);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isSameAs(lastError);

        verify(inner, times(3)).orderPaid(order);
    }

    @Test
    void другие_исключения_не_повторяются() {
        IllegalArgumentException error = new IllegalArgumentException("Некорректные данные");

        doThrow(error).when(inner).orderPaid(order);

        assertThatThrownBy(() -> notifier.orderPaid(order))
                .isSameAs(error);

        verify(inner).orderPaid(order);
    }

    @Test
    void при_одной_попытке_повтора_нет() {
        RetryingNotifier singleAttempt = new RetryingNotifier(inner, 1);

        doThrow(new NotificationFailedException("Ошибка"))
                .when(inner).orderPaid(order);

        assertThatThrownBy(() -> singleAttempt.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class);

        verify(inner).orderPaid(order);
    }

    @Test
    void количество_попыток_должно_быть_положительным() {
        assertThatThrownBy(() -> new RetryingNotifier(inner, 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new RetryingNotifier(inner, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}