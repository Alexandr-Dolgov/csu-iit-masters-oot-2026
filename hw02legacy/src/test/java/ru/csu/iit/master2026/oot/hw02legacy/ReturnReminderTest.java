package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    /** Шпион (spy): запоминает отправленные письма, чтобы тест проверил состояние после запуска. */
    private static final class RecordingMailer implements Mailer {
        record Sent(String to, String text) {
        }

        final List<Sent> messages = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            messages.add(new Sent(to, text));
        }
    }

    @Test
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        // Заглушка (stub): подставляет заранее подготовленные данные вместо RentalDatabase.
        RentalSource stub = () -> List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 11), 15_000, 100_000)
        );
        RecordingMailer spy = new RecordingMailer();

        int sent = new ReturnReminder(clock, stub, spy).run();

        assertThat(sent).isEqualTo(1);
        assertThat(spy.messages).containsExactly(
                new RecordingMailer.Sent("anna@example.ru",
                        "Завтра последний день: верните «Палатка» до 11.12.2026.")
        );
    }

    @Test
    void все_правила_напоминаний_и_штрафов_с_заглушкой_и_шпионом(Clock clock) {
        RentalSource stub = () -> List.of(
                // до срока 2 дня — письма быть не должно
                new Rental("Термос", "skip@example.ru", LocalDate.of(2026, 12, 12), 5_000, 30_000),
                // срок сегодня
                new Rental("Спальник", "today@example.ru", LocalDate.of(2026, 12, 10), 10_000, 50_000),
                // просрочка 3 дня, штраф меньше залога: 3 * 150.00 = 450.00
                new Rental("Палатка", "late@example.ru", LocalDate.of(2026, 12, 7), 15_000, 100_000),
                // просрочка 5 дней, штраф ограничен залогом: min(5 * 100.00, 300.00) = 300.00
                new Rental("Фонарь", "cap@example.ru", LocalDate.of(2026, 12, 5), 10_000, 30_000)
        );
        RecordingMailer spy = new RecordingMailer();

        int sent = new ReturnReminder(clock, stub, spy).run();

        assertThat(sent).isEqualTo(3);
        assertThat(spy.messages).containsExactly(
                new RecordingMailer.Sent("today@example.ru", "Сегодня последний день: верните «Спальник»."),
                new RecordingMailer.Sent("late@example.ru", "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."),
                new RecordingMailer.Sent("cap@example.ru", "Просрочка 5 дн. по «Фонарь»: штраф 300.00 руб. Залог удержан полностью.")
        );
    }

    @Test
    void если_до_срока_больше_дня_мок_почты_не_вызывается(Clock clock) {
        RentalSource stub = () -> List.of(
                new Rental("Коврик", "a@example.ru", LocalDate.of(2026, 12, 15), 5_000, 20_000)
        );
        // Мок Mockito: проверяет поведение (что send вообще не вызывался).
        Mailer mockMailer = mock(Mailer.class);

        int sent = new ReturnReminder(clock, stub, mockMailer).run();

        assertThat(sent).isZero();
        verifyNoInteractions(mockMailer);
    }

    @Test
    void ошибка_отправки_останавливает_остальные_письма_проверка_моком(Clock clock) {
        RentalSource stub = () -> List.of(
                new Rental("Палатка", "first@example.ru", LocalDate.of(2026, 12, 10), 10_000, 50_000),
                new Rental("Спальник", "second@example.ru", LocalDate.of(2026, 12, 10), 10_000, 50_000)
        );
        Mailer mockMailer = mock(Mailer.class);
        doThrow(new RuntimeException("SMTP упал"))
                .when(mockMailer).send("first@example.ru", "Сегодня последний день: верните «Палатка».");

        assertThatThrownBy(() -> new ReturnReminder(clock, stub, mockMailer).run())
                .isInstanceOf(RuntimeException.class)
                .hasMessage("SMTP упал");

        verify(mockMailer).send("first@example.ru", "Сегодня последний день: верните «Палатка».");
        verifyNoMoreInteractions(mockMailer);
    }

    @Test
    @FixedClock("2026-12-15T23:30:00+05:00")
    void аннотация_на_методе_важнее_аннотации_на_классе(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-15T18:30:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.of("+05:00"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    void без_швов_конструктор_по_умолчанию_ведёт_себя_как_раньше() {
        assertThatThrownBy(() -> new ReturnReminder().run())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Нет подключения к базе");
    }

    @Test
    void без_аннотации_FixedClockExtension_бросает_понятную_ошибку() throws NoSuchMethodException {
        FixedClockExtension extension = new FixedClockExtension();
        var parameterContext = mock(org.junit.jupiter.api.extension.ParameterContext.class);
        var extensionContext = mock(org.junit.jupiter.api.extension.ExtensionContext.class);
        var method = ReturnReminderTest.class.getDeclaredMethod("без_швов_конструктор_по_умолчанию_ведёт_себя_как_раньше");
        org.mockito.Mockito.when(extensionContext.getTestMethod()).thenReturn(java.util.Optional.of(method));
        org.mockito.Mockito.when(extensionContext.getTestClass()).thenReturn(java.util.Optional.of(Object.class));

        assertThatThrownBy(() -> extension.resolveParameter(parameterContext, extensionContext))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }
}
