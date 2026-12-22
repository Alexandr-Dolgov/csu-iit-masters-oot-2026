package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.csu.iit.master2026.oot.hw02legacy.RecordingMailer.Message;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);
    private static final String ANNA = "anna@example.ru";
    private final RecordingMailer mailer = new RecordingMailer();

    @Test
    void без_активных_аренд_писем_нет(Clock clock) {
        RentalSource rentals = List::of;

        assertThat(new ReturnReminder(clock, rentals, mailer).run()).isZero();
        assertThat(mailer.messages()).isEmpty();
    }

    @Test
    void за_два_дня_до_срока_напоминание_не_отправляется(Clock clock) {
        Rental tent = new Rental("Палатка", ANNA, TODAY.plusDays(2), 15_000, 100_000);

        assertThat(new ReturnReminder(clock, () -> List.of(tent), mailer).run()).isZero();
        assertThat(mailer.messages()).isEmpty();
    }

    @Test
    @FixedClock("2026-12-14T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        Rental tent = new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 15), 15_000, 100_000);
        RentalSource rentals = () -> List.of(tent);
        Mailer mailer = mock(Mailer.class);
        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(1);
        verify(mailer).send("anna@example.ru", "Завтра последний день: верните «Палатка» до 15.12.2026.");
    }

    @Test
    void в_день_возврата_напоминание_без_штрафа(Clock clock) {
        Rental tent = new Rental("Палатка", ANNA, TODAY, 15_000, 100_000);

        assertThat(new ReturnReminder(clock, () -> List.of(tent), mailer).run()).isOne();
        assertThat(mailer.messages()).containsExactly(
                new Message(ANNA, "Сегодня последний день: верните «Палатка»."));
    }

    @ParameterizedTest
    @CsvSource({
            "1, 15005, 100000, Просрочка 1 дн. по «Палатка»: штраф 150.05 руб.",
            "3, 15000, 100000, Просрочка 3 дн. по «Палатка»: штраф 450.00 руб.",
            "3, 15000, 45000,  Просрочка 3 дн. по «Палатка»: штраф 450.00 руб. Залог удержан полностью.",
            "10, 15000, 100000, Просрочка 10 дн. по «Палатка»: штраф 1000.00 руб. Залог удержан полностью."
    })
    void штраф_за_просрочку_ограничен_залогом(int days, long dailyFine, long deposit,
                                               String expected, Clock clock) {
        Rental tent = new Rental("Палатка", ANNA, TODAY.minusDays(days), dailyFine, deposit);

        assertThat(new ReturnReminder(clock, () -> List.of(tent), mailer).run()).isOne();
        assertThat(mailer.messages()).containsExactly(new Message(ANNA, expected));
    }

    @Test
    void учитываются_только_отправленные_письма_в_порядке_аренд(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Рюкзак", ANNA, TODAY, 500, 5000),
                new Rental("Лыжи", "vera@example.ru", TODAY.plusDays(4), 1000, 9000),
                new Rental("Велосипед", "boris@example.ru", TODAY.plusDays(1), 2000, 8000));

        assertThat(new ReturnReminder(clock, rentals, mailer).run()).isEqualTo(2);
        assertThat(mailer.messages()).containsExactly(
                new Message(ANNA, "Сегодня последний день: верните «Рюкзак»."),
                new Message("boris@example.ru", "Завтра последний день: верните «Велосипед» до 11.12.2026."));
    }

    @Test
    void ошибка_второго_письма_пробрасывается_и_останавливает_рассылку(Clock clock) {
        RentalSource rentals = () -> List.of(
                new Rental("Палатка", ANNA, TODAY, 500, 5000),
                new Rental("Лыжи", "boris@example.ru", TODAY, 1000, 9000),
                new Rental("Рюкзак", "vera@example.ru", TODAY, 500, 5000));
        Mailer smtp = mock(Mailer.class);
        IllegalStateException failure = new IllegalStateException("Почта недоступна");
        String second = "Сегодня последний день: верните «Лыжи».";
        doThrow(failure).when(smtp).send("boris@example.ru", second);
        ReturnReminder reminder = new ReturnReminder(clock, rentals, smtp);

        assertThatThrownBy(reminder::run).isSameAs(failure);
        var order = inOrder(smtp);
        order.verify(smtp).send(ANNA, "Сегодня последний день: верните «Палатка».");
        order.verify(smtp).send("boris@example.ru", second);
        verifyNoMoreInteractions(smtp);
    }
}
