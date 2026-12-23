package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-14T00:15:00+05:00")
class ReturnReminderTest {

    record Letter(String to, String text) {
    }

    static class MailSpy implements Mailer {
        final List<Letter> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(new Letter(to, text));
        }
    }

    private final MailSpy mail = new MailSpy();

    private Rental rental(int day) {
        return new Rental("Палатка", "a@example.ru", LocalDate.of(2026, 12, day), 15000, 60000);
    }

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RentalSource rentals = () -> List.of(rental(15), rental(16));
        assertThat(new ReturnReminder(clock, rentals, mail).run()).isEqualTo(1);
        assertThat(mail.sent).containsExactly(new Letter("a@example.ru",
                "Завтра последний день: верните «Палатка» до 15.12.2026."));
    }

    @Test
    @FixedClock("2026-12-15T23:59:00-03:00")
    void methodClockOverridesClassClock(Clock clock) {
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(-3));
        assertThat(clock.instant()).isEqualTo(java.time.Instant.parse("2026-12-16T02:59:00Z"));
        assertThat(new ReturnReminder(clock, () -> List.of(rental(15)), mail).run()).isEqualTo(1);
        assertThat(mail.sent).containsExactly(new Letter("a@example.ru", "Сегодня последний день: верните «Палатка»."));
    }

    @Test
    void finesStopAtDeposit(Clock clock) {
        RentalSource rentals = () -> List.of(rental(11), rental(10), rental(9));
        assertThat(new ReturnReminder(clock, rentals, mail).run()).isEqualTo(3);
        assertThat(mail.sent).extracting(Letter::text).containsExactly(
                "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.",
                "Просрочка 4 дн. по «Палатка»: штраф 600.00 руб. Залог удержан полностью.",
                "Просрочка 5 дн. по «Палатка»: штраф 600.00 руб. Залог удержан полностью.");
    }

    @Test
    void mailFailureStopsSending(Clock clock) {
        Mailer mailer = mock(Mailer.class);
        var failure = new IllegalStateException("Нет связи");
        doThrow(failure).when(mailer).send(anyString(), anyString());
        var reminder = new ReturnReminder(clock, () -> List.of(rental(14), rental(15)), mailer);
        assertThatThrownBy(reminder::run).isSameAs(failure);
        verify(mailer).send("a@example.ru", "Сегодня последний день: верните «Палатка».");
        verifyNoMoreInteractions(mailer);
    }
}
