package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    record Letter(String to, String text) {
    }

    static class SpyMailer implements Mailer {

        final List<Letter> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(new Letter(to, text));
        }
    }

    @Test
    void sendsRemindersAndCalculatesFines(Clock clock) {
        LocalDate today = LocalDate.now(clock);

        RentalSource rentals = () -> List.of(
                new Rental("Палатка", "anna@example.ru",
                        today.plusDays(1), 15000, 100000),

                new Rental("Велосипед", "boris@example.ru",
                        today, 15000, 100000),

                new Rental("Лыжи", "vera@example.ru",
                        today.minusDays(3), 15000, 100000),

                new Rental("Лодка", "ivan@example.ru",
                        today.minusDays(2), 15000, 20000),

                new Rental("Шлем", "anna@example.ru",
                        today.plusDays(2), 15000, 100000)
        );

        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        int sent = reminder.run();

        assertThat(sent).isEqualTo(4);

        assertThat(mailer.sent).containsExactly(
                new Letter("anna@example.ru",
                        "Завтра последний день: верните «Палатка» до 11.12.2026."),

                new Letter("boris@example.ru",
                        "Сегодня последний день: верните «Велосипед»."),

                new Letter("vera@example.ru",
                        "Просрочка 3 дн. по «Лыжи»: штраф 450.00 руб."),

                new Letter("ivan@example.ru",
                        "Просрочка 2 дн. по «Лодка»: штраф 200.00 руб. Залог удержан полностью.")
        );
    }

    @Test
    void stopsWhenSendingFails(Clock clock) {
        LocalDate today = LocalDate.now(clock);

        Rental first = new Rental(
                "Палатка", "anna@example.ru",
                today, 15000, 100000);

        Rental second = new Rental(
                "Лыжи", "vera@example.ru",
                today, 15000, 100000);

        RentalSource rentals = () -> List.of(first, second);

        Mailer mailer = mock(Mailer.class);

        doThrow(new IllegalStateException("Ошибка отправки"))
                .when(mailer)
                .send(eq("anna@example.ru"), anyString());

        ReturnReminder reminder =
                new ReturnReminder(clock, rentals, mailer);

        assertThatThrownBy(reminder::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Ошибка отправки");

        verify(mailer, times(1)).send(eq("anna@example.ru"), anyString());
        verifyNoMoreInteractions(mailer);
    }

    @Test
    @FixedClock("2026-12-11T00:00:00-03:00")
    void methodClockOverridesClassClock(Clock clock) {

        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 11));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(-3));
    }

    @Test
    void sendsNothingWhenNothingIsDue(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Шлем", "anna@example.ru",
                        LocalDate.now(clock).plusDays(2),
                        15000, 100000)
        );
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isZero();
        verifyNoInteractions(mailer);
    }
}