package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Правила из javadoc {@link ReturnReminder} закреплены через швы:
 * часы — {@link FixedClock}, вещи — заглушка, письма — шпион или мок Mockito.
 */
@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY.plusDays(1), 0, 0));

        assertThat(reminder.run()).isEqualTo(1);

        assertThat(mailer.sent()).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Завтра последний день: верните «Палатка» до 11.12.2026."));
    }

    @Test
    void срок_сегодня_письмо_без_даты(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY, 0, 0));

        assertThat(reminder.run()).isEqualTo(1);

        assertThat(mailer.sent()).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Сегодня последний день: верните «Палатка»."));
    }

    @Test
    void до_срока_больше_дня_письма_нет(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY.plusDays(2), 0, 0));

        assertThat(reminder.run()).isZero();
        assertThat(mailer.sent()).isEmpty();
    }

    @Test
    void просрочка_считает_штраф_по_дням(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY.minusDays(3), 15_000, 100_000));

        assertThat(reminder.run()).isEqualTo(1);

        assertThat(mailer.sent()).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."));
    }

    @Test
    void штраф_упирается_в_залог_и_залог_удержан(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY.minusDays(10), 10_000, 30_000));

        assertThat(reminder.run()).isEqualTo(1);

        assertThat(mailer.sent()).containsExactly(new SpyMailer.Letter(
                "anna@example.ru",
                "Просрочка 10 дн. по «Палатка»: штраф 300.00 руб. Залог удержан полностью."));
    }

    @Test
    void несколько_вещей_считает_только_нужные_письма(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        ReturnReminder reminder = reminder(clock, mailer,
                rental("Палатка", "anna@example.ru", TODAY.plusDays(1), 0, 0),
                rental("Кружка", "boris@example.ru", TODAY, 0, 0),
                rental("Спальник", "anna@example.ru", TODAY.plusDays(2), 0, 0),
                rental("Фонарь", "boris@example.ru", TODAY.minusDays(2), 10_000, 100_000));

        assertThat(reminder.run()).isEqualTo(3);

        assertThat(mailer.sent()).containsExactly(
                new SpyMailer.Letter("anna@example.ru",
                        "Завтра последний день: верните «Палатка» до 11.12.2026."),
                new SpyMailer.Letter("boris@example.ru",
                        "Сегодня последний день: верните «Кружка»."),
                new SpyMailer.Letter("boris@example.ru",
                        "Просрочка 2 дн. по «Фонарь»: штраф 200.00 руб."));
    }

    @Test
    void источник_запрашивается_один_раз(Clock clock) {
        RentalSource rentals = mock(RentalSource.class);
        when(rentals.findActive()).thenReturn(List.of(
                rental("Палатка", "anna@example.ru", TODAY.plusDays(1), 0, 0)));
        ReturnReminder reminder = new ReturnReminder(clock, rentals, new SpyMailer());

        assertThat(reminder.run()).isEqualTo(1);

        verify(rentals).findActive();
    }

    @Test
    void конструктор_без_параметров_создаётся_без_сети_и_базы() {
        assertThatCode(() -> new ReturnReminder()).doesNotThrowAnyException();
    }

    @Test
    void конструктор_без_параметров_идёт_в_прежнюю_базу() {
        assertThatThrownBy(() -> new ReturnReminder().run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет подключения к базе rental-db:5432");
    }

    @Test
    void сбой_почты_летит_наружу_и_останавливает_рассылку(Clock clock) {
        Mailer mailer = mock(Mailer.class);
        Rental first = rental("Палатка", "anna@example.ru", TODAY.plusDays(1), 0, 0);
        Rental second = rental("Кружка", "boris@example.ru", TODAY, 0, 0);
        doThrow(new UncheckedIOException(new IOException("нет сети")))
                .when(mailer).send("anna@example.ru",
                        "Завтра последний день: верните «Палатка» до 11.12.2026.");

        ReturnReminder reminder = reminder(clock, mailer, first, second);

        assertThatThrownBy(reminder::run)
                .isInstanceOf(UncheckedIOException.class)
                .hasMessageContaining("нет сети");

        verify(mailer).send("anna@example.ru",
                "Завтра последний день: верните «Палатка» до 11.12.2026.");
        verify(mailer, never()).send("boris@example.ru",
                "Сегодня последний день: верните «Кружка».");
    }

    private static ReturnReminder reminder(Clock clock, Mailer mailer, Rental... rentals) {
        return new ReturnReminder(clock, new StubRentalSource(rentals), mailer);
    }

    private static Rental rental(String item, String email, LocalDate due, long dailyFine, long deposit) {
        return new Rental(item, email, due, dailyFine, deposit);
    }
}
