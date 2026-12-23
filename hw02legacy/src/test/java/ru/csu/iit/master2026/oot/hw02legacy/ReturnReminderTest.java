package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@FixedClock("2026-12-14T10:00:00+05:00")
class ReturnReminderTest {

    private record Letter(String to, String text) {}

    private final List<Letter> letters = new ArrayList<>();
    private final Mailer mailer = (to, text) -> letters.add(new Letter(to, text));

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 15), 15000, 50000));

        int sent = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(letters).containsExactly(new Letter("anna@example.ru",
                "Завтра последний день: верните «Палатка» до 15.12.2026."));
    }

    @Test
    void сегодня_пишем_а_за_два_дня_до_срока_нет(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Лодка", "anna@example.ru", LocalDate.of(2026, 12, 16), 15000, 50000),
                new Rental("Стул", "boris@example.ru", LocalDate.of(2026, 12, 14), 15000, 50000));

        int sent = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(letters).containsExactly(new Letter("boris@example.ru", "Сегодня последний день: верните «Стул»."));
    }

    @Test
    void штраф_за_просрочку_не_превышает_залог(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Лыжи", "anna@example.ru", LocalDate.of(2026, 12, 11), 15000, 50000),
                new Rental("Сани", "boris@example.ru", LocalDate.of(2026, 12, 9), 15000, 50000),
                new Rental("Палатка", "vera@example.ru", LocalDate.of(2026, 12, 12), 10025, 20050));

        int sent = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(sent).isEqualTo(3);
        assertThat(letters).containsExactly(
                new Letter("anna@example.ru", "Просрочка 3 дн. по «Лыжи»: штраф 450.00 руб."),
                new Letter("boris@example.ru", "Просрочка 5 дн. по «Сани»: штраф 500.00 руб. Залог удержан полностью."),
                new Letter("vera@example.ru", "Просрочка 2 дн. по «Палатка»: штраф 200.50 руб. Залог удержан полностью."));
    }
}
