package ru.csu.iit.master2026.oot.hw02legacy;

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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReturnReminderTest {

    /**
     * Бомба: внутри run() — сегодняшняя дата, база и почта. Тест не может ни подставить вещи,
     * ни узнать, какие письма ушли, ни выбрать «сегодня». Без швов он только упадёт.
     */
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    private record Sent(String to, String text) {}

    /** Шпион: запоминает, что и куда отправили. */
    private static final class RecordingMailer implements Mailer {
        final List<Sent> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(new Sent(to, text));
        }
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        Rental rental = new Rental("Палатка", "anna@example.ru",
                TODAY.plusDays(1), 15_000, 300_000);
        RecordingMailer mailer = new RecordingMailer();
        RentalSource source = () -> List.of(rental); // заглушка

        int sent = new ReturnReminder(clock, source, mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                new Sent("anna@example.ru",
                        "Завтра последний день: верните «Палатка» до 11.12.2026."));
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void срок_сегодня(Clock clock) {
        Rental rental = new Rental("Палатка", "anna@example.ru",
                TODAY, 15_000, 300_000);
        RecordingMailer mailer = new RecordingMailer();

        int sent = new ReturnReminder(clock, () -> List.of(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                new Sent("anna@example.ru", "Сегодня последний день: верните «Палатка»."));
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void просрочка_штраф_и_залог(Clock clock) {
        Rental partial = new Rental("Палатка", "a@example.ru",
                TODAY.minusDays(3), 15_000, 100_000);
        Rental capped = new Rental("Кайак", "b@example.ru",
                TODAY.minusDays(2), 20_000, 30_000);
        RecordingMailer mailer = new RecordingMailer();

        int sent = new ReturnReminder(clock, () -> List.of(partial, capped), mailer).run();

        assertThat(sent).isEqualTo(2);
        assertThat(mailer.sent).containsExactly(
                new Sent("a@example.ru",
                        "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."),
                new Sent("b@example.ru",
                        "Просрочка 2 дн. по «Кайак»: штраф 300.00 руб. Залог удержан полностью."));
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void до_срока_больше_дня_письма_нет(Clock clock) {
        Rental rental = new Rental("Палатка", "anna@example.ru",
                TODAY.plusDays(2), 15_000, 300_000);
        Mailer stubMailer = (to, text) -> {
            throw new AssertionError("Письма быть не должно");
        };

        int sent = new ReturnReminder(clock, () -> List.of(rental), stubMailer).run();

        assertThat(sent).isZero();
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void mock_проверяет_отправку(Clock clock) {
        Rental rental = new Rental("Палатка", "anna@example.ru",
                TODAY, 15_000, 300_000);
        RentalSource source = mock(RentalSource.class);
        Mailer mailer = mock(Mailer.class);
        when(source.findActive()).thenReturn(List.of(rental));

        int sent = new ReturnReminder(clock, source, mailer).run();

        assertThat(sent).isEqualTo(1);
        verify(mailer).send("anna@example.ru",
                "Сегодня последний день: верните «Палатка».");
        verifyNoMoreInteractions(mailer);
    }
    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void сбой_отправки_останавливает_рассылку(Clock clock) {
        Rental first = new Rental("Палатка", "a@example.ru", TODAY, 15_000, 300_000);
        Rental second = new Rental("Кайак", "b@example.ru", TODAY, 15_000, 300_000);
        Mailer mailer = mock(Mailer.class);
        doThrow(new IllegalStateException("boom"))
                .when(mailer).send(anyString(), anyString());

        assertThatThrownBy(() ->
                new ReturnReminder(clock, () -> List.of(first, second), mailer).run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");

        verify(mailer).send(eq("a@example.ru"), anyString());
        verifyNoMoreInteractions(mailer);
    }
}
