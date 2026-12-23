package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    private record SentMail(String to, String text) {}

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Палатка", "a@example.ru", LocalDate.of(2026, 12, 15), 10_000, 50_000)
        );

        List<SentMail> sentMails = new ArrayList<>();
        Mailer mailer = (to, text) -> sentMails.add(new SentMail(to, text));

        int count = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(count).isEqualTo(1);
        assertThat(sentMails).containsExactly(
                new SentMail("a@example.ru", "Завтра последний день: верните «Палатка» до 15.12.2026.")
        );
    }

    @Test
    void сегодня_и_больше_дня_до_срока(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Велосипед", "b@example.ru", LocalDate.of(2026, 12, 10), 5_000, 30_000),
                new Rental("Каяк", "c@example.ru", LocalDate.of(2026, 12, 12), 5_000, 30_000)
        );
        Mailer mailer = mock(Mailer.class);

        int count = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(count).isEqualTo(1);
        verify(mailer).send("b@example.ru", "Сегодня последний день: верните «Велосипед».");
        verifyNoMoreInteractions(mailer);
    }

    @Test
    void просрочка_с_ограничением_по_залогу(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Палатка", "d@example.ru", LocalDate.of(2026, 12, 7), 15_000, 45_000),
                new Rental("Дрель", "e@example.ru", LocalDate.of(2026, 12, 1), 15_000, 45_000)
        );
        List<SentMail> sentMails = new ArrayList<>();
        Mailer mailer = (to, text) -> sentMails.add(new SentMail(to, text));

        int count = new ReturnReminder(clock, rentals, mailer).run();

        assertThat(count).isEqualTo(2);
        assertThat(sentMails).containsExactly(
                new SentMail("d@example.ru", "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб. Залог удержан полностью."),
                new SentMail("e@example.ru", "Просрочка 9 дн. по «Дрель»: штраф 450.00 руб. Залог удержан полностью.")
        );
    }

    @Test
    void ошибка_отправки_прерывает_цикл_и_пробрасывается(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Вещь 1", "1@example.ru", LocalDate.of(2026, 12, 10), 1000, 5000),
                new Rental("Вещь 2", "2@example.ru", LocalDate.of(2026, 12, 10), 1000, 5000)
        );
        Mailer mailer = mock(Mailer.class);
        RuntimeException boom = new IllegalStateException("SMTP down");
        doThrow(boom).when(mailer).send(eq("1@example.ru"), anyString());

        assertThatThrownBy(() -> new ReturnReminder(clock, rentals, mailer).run())
                .isSameAs(boom);
        verify(mailer, times(1)).send(eq("1@example.ru"), anyString());
        verify(mailer, never()).send(eq("2@example.ru"), anyString());
    }
}
