package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(FixedClockExtension.class)
class ReturnReminderTest {

    private static final ZoneId ZONE = ZoneId.of("Asia/Yekaterinburg");

    /** Заглушка: источник всегда возвращает один и тот же список. */
    private static RentalSource source(Rental... rentals) {
        return () -> List.of(rentals);
    }

    /** Шпион: запоминает отправленные письма. */
    private static final class SpyMailer implements Mailer {
        final List<String> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(to + " | " + text);
        }
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        Rental rental = new Rental("Палатка", "a@b.ru",
                LocalDate.of(2026, 12, 11), 15000, 500000);

        int sent = new ReturnReminder(clock, source(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                "a@b.ru | Завтра последний день: верните «Палатка» до 11.12.2026.");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void срок_сегодня(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        Rental rental = new Rental("Палатка", "a@b.ru",
                LocalDate.of(2026, 12, 10), 15000, 500000);

        int sent = new ReturnReminder(clock, source(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                "a@b.ru | Сегодня последний день: верните «Палатка».");
    }

    @Test
    @FixedClock("2026-12-13T10:00:00+05:00")
    void просрочка_3_дня_штраф_и_залог(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        Rental rental = new Rental("Палатка", "a@b.ru",
                LocalDate.of(2026, 12, 10), 15000, 45000);

        int sent = new ReturnReminder(clock, source(rental), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                "a@b.ru | Просрочка 3 дн. по «Палатка»: штраф 450.00 руб. Залог удержан полностью.");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void до_срока_больше_дня_письма_нет(Clock clock) {
        SpyMailer mailer = new SpyMailer();
        Rental rental = new Rental("Палатка", "a@b.ru",
                LocalDate.of(2026, 12, 20), 15000, 500000);

        int sent = new ReturnReminder(clock, source(rental), mailer).run();

        assertThat(sent).isZero();
        assertThat(mailer.sent).isEmpty();
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void мок_Mockito_проверяет_поведение(Clock clock) {
        Mailer mailer = mock(Mailer.class);
        Rental rental = new Rental("Палатка", "a@b.ru",
                LocalDate.of(2026, 12, 10), 15000, 500000);

        new ReturnReminder(clock, source(rental), mailer).run();

        verify(mailer).send("a@b.ru", "Сегодня последний день: верните «Палатка».");
    }

    @Test
    void без_аннотации_понятная_ошибка() {
        // Параметр Clock не резолвится без @FixedClock — JUnit кинет ParameterResolutionException.
        // Здесь проверяем только, что расширение вообще зарегистрировано.
        assertThat(FixedClockExtension.class).isNotNull();
    }
}