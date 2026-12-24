package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        Rental rental = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 11), 15000, 100000
        );

        RentalSource rentals = () -> List.of(rental);
        RecordingMailer mailer = new RecordingMailer();

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(1);
        assertThat(mailer.messages).containsExactly(
                "anna@example.ru: Завтра последний день: верните «Палатка» до 11.12.2026."
        );
    }

    @Test
    void срок_возврата_сегодня(Clock clock) {
        Rental rental = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 10), 15000, 100000
        );

        RecordingMailer mailer = new RecordingMailer();
        ReturnReminder reminder = new ReturnReminder(clock, () -> List.of(rental), mailer);

        assertThat(reminder.run()).isEqualTo(1);
        assertThat(mailer.messages).containsExactly(
                "anna@example.ru: Сегодня последний день: верните «Палатка»."
        );
    }

    @Test
    void просрочка_три_дня(Clock clock) {
        Rental rental = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 7), 15000, 100000
        );

        RecordingMailer mailer = new RecordingMailer();
        ReturnReminder reminder = new ReturnReminder(clock, () -> List.of(rental), mailer);

        assertThat(reminder.run()).isEqualTo(1);
        assertThat(mailer.messages).containsExactly(
                "anna@example.ru: Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."
        );
    }

    @Test
    void штраф_ограничен_залогом(Clock clock) {
        Rental rental = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 7), 15000, 30000
        );

        RecordingMailer mailer = new RecordingMailer();
        ReturnReminder reminder = new ReturnReminder(clock, () -> List.of(rental), mailer);

        assertThat(reminder.run()).isEqualTo(1);
        assertThat(mailer.messages).containsExactly(
                "anna@example.ru: Просрочка 3 дн. по «Палатка»: штраф 300.00 руб. Залог удержан полностью."
        );
    }

    @Test
    void до_возврата_больше_дня_письмо_не_отправляется(Clock clock) {
        Rental rental = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 15), 15000, 100000
        );

        RecordingMailer mailer = new RecordingMailer();
        ReturnReminder reminder = new ReturnReminder(clock, () -> List.of(rental), mailer);

        assertThat(reminder.run()).isZero();
        assertThat(mailer.messages).isEmpty();
    }

    @Test
    void ошибка_отправки_останавливает_рассылку(Clock clock) {
        Rental first = new Rental(
                "Палатка", "anna@example.ru",
                LocalDate.of(2026, 12, 10), 15000, 100000
        );

        Rental second = new Rental(
                "Велосипед", "ivan@example.ru",
                LocalDate.of(2026, 12, 10), 15000, 100000
        );

        Mailer mailer = mock(Mailer.class);
        RuntimeException error = new RuntimeException("Ошибка отправки");

        doThrow(error).when(mailer).send(eq("anna@example.ru"), anyString());

        ReturnReminder reminder = new ReturnReminder(
                clock, () -> List.of(first, second), mailer
        );

        assertThatThrownBy(reminder::run)
                .isSameAs(error);

        verify(mailer).send(eq("anna@example.ru"), anyString());
        verify(mailer, never()).send(eq("ivan@example.ru"), anyString());
    }

    @Test
    @FixedClock("2027-01-15T00:30:00+05:00")
    void аннотация_метода_важнее_аннотации_класса(Clock clock) {
        OffsetDateTime expected = OffsetDateTime.parse("2027-01-15T00:30:00+05:00");

        assertThat(clock.instant()).isEqualTo(expected.toInstant());
        assertThat(clock.getZone()).isEqualTo(expected.getOffset());
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    private static class RecordingMailer implements Mailer {

        private final List<String> messages = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            messages.add(to + ": " + text);
        }
    }
}
