package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

/**
 * Закрепляет поведение {@code run()} до рефакторинга. Двойники: вещи — заглушка (лямбда с готовым
 * списком), письма — шпион там, где важен текст, и мок там, где важен сам вызов или его отсутствие.
 */
@FixedClock("2026-12-14T10:00:00+05:00")
class ReturnReminderTest {

    /** Шпион: ничего не отправляет, запоминает письма. */
    static final class SpyMailer implements Mailer {
        final List<String> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(to + ": " + text);
        }
    }

    private final SpyMailer spy = new SpyMailer();

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        int sent = new ReturnReminder(clock, tentDue("2026-12-15"), spy).run();

        assertThat(sent).isEqualTo(1);
        assertThat(spy.sent).containsExactly(
                "anna@example.ru: Завтра последний день: верните «Палатка» до 15.12.2026.");
    }

    @Test
    void срок_сегодня(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-12-14"), spy).run();

        assertThat(spy.sent).containsExactly("anna@example.ru: Сегодня последний день: верните «Палатка».");
    }

    @Test
    void просрочка_штраф_за_каждый_день(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-12-11"), spy).run();

        assertThat(spy.sent).containsExactly(
                "anna@example.ru: Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.");
    }

    @Test
    void за_день_до_залога_пометки_ещё_нет(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-12-05"), spy).run();

        assertThat(spy.sent).containsExactly(
                "anna@example.ru: Просрочка 9 дн. по «Палатка»: штраф 1350.00 руб.");
    }

    @Test
    void штраф_ровно_залог_залог_удержан(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-12-04"), spy).run();

        assertThat(spy.sent).containsExactly(
                "anna@example.ru: Просрочка 10 дн. по «Палатка»: штраф 1500.00 руб. Залог удержан полностью.");
    }

    @Test
    void штраф_не_больше_залога(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-11-14"), spy).run();

        assertThat(spy.sent).containsExactly(
                "anna@example.ru: Просрочка 30 дн. по «Палатка»: штраф 1500.00 руб. Залог удержан полностью.");
    }

    @Test
    void до_срока_два_дня_письма_нет(Clock clock) {
        Mailer mailer = mock(Mailer.class);

        assertThat(new ReturnReminder(clock, tentDue("2026-12-16"), mailer).run()).isZero();

        verifyNoInteractions(mailer);
    }

    @Test
    @FixedClock("2026-12-14T23:59:59+05:00")
    void сегодня_по_смещению_часов_а_не_по_UTC(Clock clock) {
        new ReturnReminder(clock, tentDue("2026-12-14"), spy).run();

        assertThat(spy.sent).containsExactly("anna@example.ru: Сегодня последний день: верните «Палатка».");
    }

    @Test
    void считает_только_отправленные(Clock clock) {
        RentalSource rentals = () -> List.of(
                tent("anna@example.ru", "2026-12-14"),
                tent("boris@example.ru", "2026-12-20"),
                tent("vera@example.ru", "2026-12-15"));

        assertThat(new ReturnReminder(clock, rentals, spy).run()).isEqualTo(2);
        assertThat(spy.sent).extracting(mail -> mail.substring(0, mail.indexOf(':')))
                .containsExactly("anna@example.ru", "vera@example.ru");
    }

    @Test
    void сбой_отправки_летит_дальше_остальные_письма_не_уходят(Clock clock) {
        Mailer mailer = mock(Mailer.class);
        IllegalStateException failure = new IllegalStateException("сеть недоступна");
        doThrow(failure).when(mailer).send(eq("anna@example.ru"), any());
        RentalSource rentals = () -> List.of(
                tent("anna@example.ru", "2026-12-14"), tent("boris@example.ru", "2026-12-14"));

        assertThatThrownBy(() -> new ReturnReminder(clock, rentals, mailer).run()).isSameAs(failure);

        verify(mailer).send(eq("anna@example.ru"), any());
        verify(mailer, never()).send(eq("boris@example.ru"), any());
        verifyNoMoreInteractions(mailer);
    }

    @Test
    void конструктор_без_параметров_по_прежнему_идёт_в_базу() {
        ReturnReminder reminder = new ReturnReminder();

        assertThatThrownBy(reminder::run)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет подключения к базе rental-db:5432");
    }

    private static RentalSource tentDue(String due) {
        return () -> List.of(tent("anna@example.ru", due));
    }

    /** Штраф 150 руб. в день, залог 1500 руб.: залог исчерпан на десятый день. */
    private static Rental tent(String email, String due) {
        return new Rental("Палатка", email, LocalDate.parse(due), 15_000, 150_000);
    }
}
