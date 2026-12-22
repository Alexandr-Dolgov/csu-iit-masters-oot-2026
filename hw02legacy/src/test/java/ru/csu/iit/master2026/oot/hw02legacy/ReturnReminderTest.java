package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(FixedClockExtension.class)
class ReturnReminderTest {

    private static Rental rental(String item, String due, long dailyFine, long deposit) {
        return new Rental(item, "client@example.ru", LocalDate.parse(due), dailyFine, deposit);
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        // Заглушка: одна вещь со сроком завтра
        RentalSource source = () -> List.of(rental("Палатка", "2026-12-11", 15000, 500000));
        List<String> sent = new ArrayList<>();
        Mailer mailer = (to, text) -> sent.add(to + ": " + text);

        int count = new ReturnReminder(clock, source, mailer).run();

        assertThat(count).isEqualTo(1);
        assertThat(sent).containsExactly(
                "client@example.ru: Завтра последний день: верните «Палатка» до 11.12.2026.");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void срок_сегодня(Clock clock) {
        RentalSource source = () -> List.of(rental("Палатка", "2026-12-10", 15000, 500000));
        List<String> sent = new ArrayList<>();
        Mailer mailer = (to, text) -> sent.add(text);

        new ReturnReminder(clock, source, mailer).run();

        assertThat(sent).containsExactly("Сегодня последний день: верните «Палатка».");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void просрочка_3_дня(Clock clock) {
        RentalSource source = () -> List.of(rental("Палатка", "2026-12-07", 15000, 500000));
        List<String> sent = new ArrayList<>();
        Mailer mailer = (to, text) -> sent.add(text);

        new ReturnReminder(clock, source, mailer).run();

        assertThat(sent).containsExactly("Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void штраф_дошёл_до_залога(Clock clock) {
        // 10 дней × 15000 = 150000, но залог 100000 — штраф упирается в залог
        RentalSource source = () -> List.of(rental("Палатка", "2026-11-30", 15000, 100000));
        List<String> sent = new ArrayList<>();
        Mailer mailer = (to, text) -> sent.add(text);

        new ReturnReminder(clock, source, mailer).run();

        assertThat(sent).containsExactly(
                "Просрочка 10 дн. по «Палатка»: штраф 1000.00 руб. Залог удержан полностью.");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void до_срока_больше_дня_письма_нет(Clock clock) {
        RentalSource source = () -> List.of(rental("Палатка", "2026-12-20", 15000, 500000));
        List<String> sent = new ArrayList<>();
        Mailer mailer = (to, text) -> sent.add(text);

        int count = new ReturnReminder(clock, source, mailer).run();

        assertThat(count).isZero();
        assertThat(sent).isEmpty();
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void ошибка_отправки_прерывает_рассылку(Clock clock) {
        RentalSource source = () -> List.of(
                rental("Палатка", "2026-12-10", 15000, 500000),
                rental("Котелок", "2026-12-10", 15000, 500000));
        Mailer mailer = (to, text) -> {
            throw new RuntimeException("SMTP упал");
        };

        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> new ReturnReminder(clock, source, mailer).run()))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SMTP упал");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void мок_mockito_проверяет_отправку(Clock clock) {
        RentalSource source = () -> List.of(rental("Палатка", "2026-12-10", 15000, 500000));
        Mailer mailer = org.mockito.Mockito.mock(Mailer.class);

        new ReturnReminder(clock, source, mailer).run();

        org.mockito.Mockito.verify(mailer).send(
                "client@example.ru", "Сегодня последний день: верните «Палатка».");
        org.mockito.Mockito.verifyNoMoreInteractions(mailer);
    }

}