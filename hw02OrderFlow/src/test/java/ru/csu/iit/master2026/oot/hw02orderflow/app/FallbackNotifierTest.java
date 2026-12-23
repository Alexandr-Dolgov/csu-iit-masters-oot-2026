package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.MovableClock;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class FallbackNotifierTest {

    private final Order order = Order.builder()
            .customer(new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001"))
            .item("Кружка", 1, Money.rubles(350))
            .delivery(new Pickup())
            .build(new OrderId("ORD-1"));
    private final NotificationFailedException failure = new NotificationFailedException("шлюз не ответил");

    private final MovableClock clock = new MovableClock("2026-12-10T10:00:00");
    private final Notifier sms = mock(Notifier.class);
    private final Notifier email = mock(Notifier.class);
    private final Notifier fallback = new FallbackNotifier(List.of(sms, email), clock);

    @Test
    void первый_канал_справился_второй_не_нужен() {
        at("10:00:00");

        fallback.orderPlaced(order);

        verify(sms).orderPlaced(order);
        verifyNoInteractions(email);
    }

    @Test
    void каждое_событие_уходит_в_запасной_канал() {
        at("10:00:00");
        doThrow(failure).when(sms).orderCancelled(order, Money.rubles(350));

        fallback.orderCancelled(order, Money.rubles(350));

        verify(email).orderCancelled(order, Money.rubles(350));
    }

    @Test
    void пример_из_условия_выключен_на_минуту_от_третьей_неудачи() {
        smsIsDown();
        for (String time : List.of("10:00:00", "10:00:10", "10:00:20")) {
            paidAt(time);
        }
        verify(sms, times(3)).orderPaid(order);
        verify(email, times(3)).orderPaid(order);
        clearInvocations(sms, email);

        paidAt("10:00:30");
        paidAt("10:01:19");
        verify(sms, never()).orderPaid(order);
        verify(email, times(2)).orderPaid(order);

        paidAt("10:01:20");
        verify(sms).orderPaid(order);
    }

    @Test
    void после_паузы_счёт_неудач_заново() {
        smsIsDown();
        for (String time : List.of("10:00:00", "10:00:10", "10:00:20")) {
            paidAt(time);
        }
        clearInvocations(sms);

        // Одной неудачи после паузы мало: нужны снова три
        for (String time : List.of("10:01:20", "10:01:21", "10:01:22", "10:01:23")) {
            paidAt(time);
        }

        verify(sms, times(3)).orderPaid(order);
    }

    @Test
    void успех_обнуляет_счётчик() {
        doThrow(failure).doThrow(failure).doNothing().doThrow(failure).when(sms).orderPaid(order);

        for (int second = 0; second < 6; second++) {
            paidAt("10:00:0" + second);
        }

        // 2 неудачи, успех, 3 неудачи: пробовали все шесть раз
        verify(sms, times(6)).orderPaid(order);
        paidAt("10:00:06");
        verify(sms, times(6)).orderPaid(order);
    }

    @Test
    void не_смог_никто() {
        at("10:00:00");
        smsIsDown();
        doThrow(new NotificationFailedException("почта лежит")).when(email).orderPaid(order);

        assertThatThrownBy(() -> fallback.orderPaid(order))
                .isInstanceOf(NotificationFailedException.class)
                .hasRootCauseMessage("почта лежит");
    }

    @Test
    void все_каналы_выключены_тоже_не_доставлено() {
        Notifier onlySms = new FallbackNotifier(List.of(sms), clock);
        smsIsDown();
        at("10:00:00");
        for (int i = 0; i < 4; i++) {
            assertThatThrownBy(() -> onlySms.orderPaid(order)).isInstanceOf(NotificationFailedException.class);
        }

        verify(sms, times(3)).orderPaid(order);
    }

    @Test
    void чужое_исключение_сразу_без_запасного_канала() {
        at("10:00:00");
        doThrow(new IllegalStateException("ошибка в коде")).when(sms).orderPaid(order);

        assertThatThrownBy(() -> fallback.orderPaid(order)).isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(email);
    }

    @Test
    void без_каналов_нельзя() {
        assertThatThrownBy(() -> new FallbackNotifier(List.of(), clock))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private void smsIsDown() {
        doThrow(failure).when(sms).orderPaid(order);
    }

    private void paidAt(String time) {
        at(time);
        fallback.orderPaid(order);
    }

    private void at(String time) {
        clock.moveTo("2026-12-10T" + time);
    }
}
