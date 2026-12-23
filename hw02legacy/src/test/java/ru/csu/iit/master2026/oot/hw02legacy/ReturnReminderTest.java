package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-14T00:15:00+05:00")
class ReturnReminderTest {

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        var today = LocalDate.now(clock);
        var rentals = List.of(new Rental("Палатка", "a@example.ru", LocalDate.of(2026, 12, 15), 15000, 60000));
        var db = mock(RentalDatabase.class);
        when(db.findActive()).thenReturn(rentals);
        try (var dates = mockStatic(LocalDate.class, CALLS_REAL_METHODS);
             var database = mockStatic(RentalDatabase.class);
             var mail = mockConstruction(SmtpMailer.class)) {
            dates.when(LocalDate::now).thenReturn(today);
            database.when(RentalDatabase::getInstance).thenReturn(db);
            assertThat(new ReturnReminder().run()).isEqualTo(1);
            verify(mail.constructed().getFirst()).send("a@example.ru",
                    "Завтра последний день: верните «Палатка» до 15.12.2026.");
        }
    }
}
