package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@FixedClock("2026-12-14T10:00:00+05:00")
class ReturnReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private final SpyMailer mailer = new SpyMailer();

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        ReturnReminder reminder = reminder(clock, tent(TODAY.plusDays(1), 15_000, 100_000));

        assertThat(reminder.run()).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Завтра последний день: верните «Палатка» до 15.12.2026."));
    }

    @Test
    void срок_сегодня_письмо_без_даты(Clock clock) {
        ReturnReminder reminder = reminder(clock, tent(TODAY, 15_000, 100_000));

        reminder.run();

        assertThat(mailer.sent).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Сегодня последний день: верните «Палатка»."));
    }

    @Test
    void до_срока_больше_дня_письма_нет(Clock clock) {
        ReturnReminder reminder = reminder(clock, tent(TODAY.plusDays(2), 15_000, 100_000));

        assertThat(reminder.run()).isZero();
        assertThat(mailer.sent).isEmpty();
    }

    @Test
    void просрочка_три_дня_штраф_ниже_залога(Clock clock) {
        ReturnReminder reminder = reminder(clock, tent(TODAY.minusDays(3), 15_000, 100_000));

        reminder.run();

        assertThat(mailer.sent).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."));
    }

    @Test
    void штраф_не_больше_залога(Clock clock) {
        ReturnReminder reminder = reminder(clock, tent(TODAY.minusDays(3), 15_000, 40_000));

        reminder.run();

        assertThat(mailer.sent).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Просрочка 3 дн. по «Палатка»: штраф 400.00 руб. Залог удержан полностью."));
    }

    @Test
    void несколько_вещей_считает_только_отправленные(Clock clock) {
        RentalSource rentals = () -> List.of(
                tent(TODAY.plusDays(1), 15_000, 100_000),
                tent(TODAY.plusDays(5), 15_000, 100_000),
                new Rental("Спальник", "boris@example.ru", TODAY, 10_000, 50_000));
        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(2);
        assertThat(mailer.sent).extracting(SpyMailer.Letter::to)
                .containsExactly("anna@example.ru", "boris@example.ru");
    }

    @Test
    void сбой_почты_останавливает_остальные_письма(Clock clock) {
        Mailer failing = mock(Mailer.class);
        Rental first = tent(TODAY, 15_000, 100_000);
        Rental second = new Rental("Спальник", "boris@example.ru", TODAY, 10_000, 50_000);
        doThrow(new IllegalStateException("почта недоступна"))
                .when(failing).send(first.email(), "Сегодня последний день: верните «Палатка».");
        ReturnReminder reminder = new ReturnReminder(clock, () -> List.of(first, second), failing);

        assertThatThrownBy(reminder::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("почта недоступна");
        verify(failing).send(first.email(), "Сегодня последний день: верните «Палатка».");
        verifyNoMoreInteractions(failing);
    }

    private ReturnReminder reminder(Clock clock, Rental rental) {
        RentalSource rentals = () -> List.of(rental);
        return new ReturnReminder(clock, rentals, mailer);
    }

    private static Rental tent(LocalDate due, long dailyFineKopecks, long depositKopecks) {
        return new Rental("Палатка", "anna@example.ru", due, dailyFineKopecks, depositKopecks);
    }
}
