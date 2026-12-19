package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReturnReminderTest {

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RentalSource rentals = () -> List.of(new Rental(
                "Палатка", "anna@example.ru", LocalDate.of(2026, 12, 15), 15_000, 50_000));

        assertThat(new ReturnReminder(clock, rentals, (to, text) -> {}).run()).isEqualTo(1);
    }
}
