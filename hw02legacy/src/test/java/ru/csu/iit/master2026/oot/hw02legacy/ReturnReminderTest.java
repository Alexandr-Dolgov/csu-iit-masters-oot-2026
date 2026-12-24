package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class ReturnReminderTest {

    private Clock fixedClock() {
        return Clock.fixed(
                Instant.parse("2026-12-14T10:00:00Z"),
                ZoneOffset.UTC
        );
    }

    private Rental createRental(LocalDate due) {
        return new Rental(
                "Палатка",
                "user@example.com",
                due,
                15_000,
                50_000
        );
    }

    @Test
    void завтра_последний_день_отправляется_напоминание() {
        Rental rental = createRental(LocalDate.of(2026, 12, 15));

        RentalSource rentals = () -> List.of(rental);

        List<String> messages = new ArrayList<>();
        Mailer mailer = (to, text) -> messages.add(text);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        assertThat(messages).containsExactly(
                "Завтра последний день: верните «Палатка» до 15.12.2026."
        );
    }

    @Test
    void сегодня_последний_день_отправляется_напоминание() {
        Rental rental = createRental(LocalDate.of(2026, 12, 14));

        RentalSource rentals = () -> List.of(rental);

        List<String> messages = new ArrayList<>();
        Mailer mailer = (to, text) -> messages.add(text);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        assertThat(messages).containsExactly(
                "Сегодня последний день: верните «Палатка»."
        );
    }

    @Test
    void при_просрочке_рассчитывается_штраф() {
        Rental rental = createRental(LocalDate.of(2026, 12, 11));

        RentalSource rentals = () -> List.of(rental);

        List<String> messages = new ArrayList<>();
        Mailer mailer = (to, text) -> messages.add(text);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        assertThat(messages.get(0)).contains("450.00 руб.");
    }

    @Test
    void штраф_не_превышает_залог() {
        Rental rental = new Rental(
                "Палатка",
                "user@example.com",
                LocalDate.of(2026, 12, 11),
                15_000,
                30_000
        );

        RentalSource rentals = () -> List.of(rental);

        List<String> messages = new ArrayList<>();
        Mailer mailer = (to, text) -> messages.add(text);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(1);
        assertThat(messages.get(0)).contains("300.00 руб.");
        assertThat(messages.get(0)).contains("Залог удержан полностью.");
    }

    @Test
    void до_возврата_больше_одного_дня_письмо_не_отправляется() {
        Rental rental = createRental(LocalDate.of(2026, 12, 20));

        RentalSource rentals = () -> List.of(rental);

        List<String> messages = new ArrayList<>();
        Mailer mailer = (to, text) -> messages.add(text);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(0);
        assertThat(messages).isEmpty();
    }

    @Test
    void mockito_проверяет_отправку_письма() {
        Rental rental = createRental(LocalDate.of(2026, 12, 15));

        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        reminder.run();

        verify(mailer).send(
                "user@example.com",
                "Завтра последний день: верните «Палатка» до 15.12.2026."
        );
    }

    @Test
    void mockito_проверяет_что_письмо_не_отправлено() {
        Rental rental = createRental(LocalDate.of(2026, 12, 20));

        RentalSource rentals = () -> List.of(rental);
        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(
                fixedClock(),
                rentals,
                mailer
        );

        int sent = reminder.run();

        assertThat(sent).isEqualTo(0);
        verify(mailer, never()).send(anyString(), anyString());
    }
}