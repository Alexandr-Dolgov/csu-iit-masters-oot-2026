package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ReturnReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    /** Заглушка: всегда отдаёт заданный список вещей. */
    private static final class FixedRentals implements RentalSource {

        private final List<Rental> rentals;

        FixedRentals(Rental... rentals) {
            this.rentals = List.of(rentals);
        }

        @Override
        public List<Rental> findActive() {
            return rentals;
        }
    }

    /** Шпион: записывает письма, чтобы тест проверил состояние. */
    private static final class RecordingMailer implements Mailer {

        record Letter(String to, String text) {
        }

        private final List<Letter> letters = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            letters.add(new Letter(to, text));
        }

        List<Letter> letters() {
            return letters;
        }
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental rental = new Rental("Палатка", "anna@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.letters()).containsExactly(
                new RecordingMailer.Letter("anna@example.com",
                        "Завтра последний день: верните «Палатка» до 11.12.2026."));
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_сегодня(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental rental = new Rental("Палатка", "anna@example.com", TODAY, 15000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.letters()).containsExactly(
                new RecordingMailer.Letter("anna@example.com",
                        "Сегодня последний день: верните «Палатка»."));
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void просрочка_три_дня_штраф_по_тарифу(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental rental = new Rental("Палатка", "anna@example.com", LocalDate.of(2026, 12, 7), 15000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.letters()).containsExactly(
                new RecordingMailer.Letter("anna@example.com",
                        "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."));
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void штраф_не_больше_залога_и_залог_удержан_полностью(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental rental = new Rental("Палатка", "anna@example.com", LocalDate.of(2026, 12, 7), 50000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.letters()).containsExactly(
                new RecordingMailer.Letter("anna@example.com",
                        "Просрочка 3 дн. по «Палатка»: штраф 1000.00 руб. Залог удержан полностью."));
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void до_срока_больше_дня_письма_нет(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental rental = new Rental("Палатка", "anna@example.com", LocalDate.of(2026, 12, 12), 15000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(rental), mailer).run();

        assertThat(sent).isZero();
        assertThat(mailer.letters()).isEmpty();
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void смешанный_список_считает_только_письма(Clock clock) {
        RecordingMailer mailer = new RecordingMailer();
        Rental later = new Rental("Лыжи", "boris@example.com", LocalDate.of(2026, 12, 15), 15000, 100000);
        Rental today = new Rental("Палатка", "anna@example.com", TODAY, 15000, 100000);
        Rental overdue = new Rental("Велосипед", "vera@example.com", LocalDate.of(2026, 12, 8), 20000, 100000);

        int sent = new ReturnReminder(clock, new FixedRentals(later, today, overdue), mailer).run();

        assertThat(sent).isEqualTo(2);
        assertThat(mailer.letters()).containsExactly(
                new RecordingMailer.Letter("anna@example.com",
                        "Сегодня последний день: верните «Палатка»."),
                new RecordingMailer.Letter("vera@example.com",
                        "Просрочка 2 дн. по «Велосипед»: штраф 400.00 руб."));
    }

    /** Мок Mockito: проверяем поведение — после сбоя отправки следующие письма не уходят. */
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void сбой_отправки_останавливает_остальные_письма(Clock clock) {
        Mailer mailer = mock(Mailer.class);
        doThrow(new UncheckedIOException(new java.io.IOException("Сеть недоступна")))
                .when(mailer).send(anyString(), anyString());
        RentalSource rentals = mock(RentalSource.class);
        when(rentals.findActive()).thenReturn(List.of(
                new Rental("Палатка", "anna@example.com", TODAY, 15000, 100000),
                new Rental("Велосипед", "vera@example.com", TODAY, 20000, 100000)));

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThatThrownBy(reminder::run).isInstanceOf(UncheckedIOException.class);
        verify(mailer, times(1)).send(eq("anna@example.com"), anyString());
        verifyNoMoreInteractions(mailer);
    }
}
