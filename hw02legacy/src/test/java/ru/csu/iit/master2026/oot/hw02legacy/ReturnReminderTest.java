package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ReturnReminderTest {

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        Rental tent = new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 15), 15_000, 100_000);
        RentalSource rentals = () -> List.of(tent);
        Mailer mailer = mock(Mailer.class);
        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(1);
        verify(mailer).send("anna@example.ru", "Завтра последний день: верните «Палатка» до 15.12.2026.");
    }
}
