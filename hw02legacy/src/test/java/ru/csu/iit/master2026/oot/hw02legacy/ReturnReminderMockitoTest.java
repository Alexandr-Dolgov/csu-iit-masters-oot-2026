package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReturnReminderMockitoTest {

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void после_ошибки_отправки_остальные_письма_не_уходят(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 14), 15000, 50000),
                new Rental("Лыжи", "boris@example.ru", LocalDate.of(2026, 12, 15), 15000, 50000));
        Mailer mailer = mock(Mailer.class);
        IllegalStateException error = new IllegalStateException("Почта недоступна");
        String text = "Сегодня последний день: верните «Палатка».";
        doThrow(error).when(mailer).send("anna@example.ru", text);
        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThatThrownBy(reminder::run).isSameAs(error);
        verify(mailer).send("anna@example.ru", text);
        verifyNoMoreInteractions(mailer);
    }
}
