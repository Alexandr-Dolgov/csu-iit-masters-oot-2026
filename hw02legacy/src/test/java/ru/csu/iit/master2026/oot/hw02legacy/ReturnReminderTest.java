package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReturnReminderTest {

    /** Реализация Spy для Mailer, сохраняющая отправленные сообщения. */
    static class RecordingMailer implements Mailer {
        private final List<String> recipients = new ArrayList<>();
        private final List<String> messages = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            recipients.add(to);
            messages.add(text);
        }

        public List<String> getRecipients() {
            return recipients;
        }

        public List<String> getMessages() {
            return messages;
        }
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        Rental rental = new Rental("Палатка", "test@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);
        RentalSource rentals = () -> List.of(rental);
        RecordingMailer mailer = new RecordingMailer();

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);
        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.getRecipients()).containsExactly("test@example.com");
        assertThat(mailer.getMessages()).containsExactly("Завтра последний день: верните «Палатка» до 11.12.2026.");
    }

    @Test
    @FixedClock("2026-12-11T10:00:00+05:00")
    void вещь_со_сроком_сегодня_одно_напоминание(Clock clock) {
        Rental rental = new Rental("Палатка", "test@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);
        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);
        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        verify(mailer).send("test@example.com", "Сегодня последний день: верните «Палатка».");
    }

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void вещь_с_просрочкой_и_штрафом(Clock clock) {
        Rental rental = new Rental("Палатка", "test@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);
        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);
        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        verify(mailer).send("test@example.com", "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.");
    }

    @Test
    @FixedClock("2026-12-25T10:00:00+05:00")
    void вещь_с_просрочкой_достигшей_залога(Clock clock) {
        Rental rental = new Rental("Палатка", "test@example.com", LocalDate.of(2026, 12, 11), 10000, 100000);
        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);
        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        verify(mailer).send("test@example.com", "Просрочка 14 дн. по «Палатка»: штраф 1000.00 руб. Залог удержан полностью.");
    }

    @Test
    @FixedClock("2026-12-05T10:00:00+05:00")
    void вещь_до_срока_больше_дня_нет_письма(Clock clock) {
        Rental rental = new Rental("Палатка", "test@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);
        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);
        int sent = reminder.run();

        assertThat(sent).isEqualTo(0);
        verifyNoInteractions(mailer);
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void исключение_при_отправке_прерывает_рассылку(Clock clock) {
        Rental rental1 = new Rental("Палатка", "test1@example.com", LocalDate.of(2026, 12, 11), 15000, 100000);
        Rental rental2 = new Rental("Рюкзак", "test2@example.com", LocalDate.of(2026, 12, 11), 10000, 50000);
        RentalSource rentals = () -> List.of(rental1, rental2);
        
        Mailer mailer = mock(Mailer.class);
        doThrow(new RuntimeException("SMTP error")).when(mailer).send(eq("test1@example.com"), anyString());

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThatThrownBy(reminder::run)
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SMTP error");

        verify(mailer).send(eq("test1@example.com"), anyString());
        verify(mailer, never()).send(eq("test2@example.com"), anyString());
    }
}
