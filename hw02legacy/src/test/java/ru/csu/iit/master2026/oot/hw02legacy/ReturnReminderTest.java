package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(FixedClockExtension.class)
@FixedClock("2026-12-10T10:00:00+05:00")
class ReturnReminderTest {

    record Letter(String to, String text){
    }

    static class SpyMailer implements Mailer{
        final List<Letter> sent = new ArrayList<>();

        @Override
        public void send(String to, String text){
            sent.add(new Letter(to, text));
        }
    }

    private Rental rental(String item, String email, LocalDate due, long dailyFine, long deposit){
        return  new Rental(item, email, due, dailyFine, deposit);
    }

    /**
     * Бомба: внутри run() — сегодняшняя дата, база и почта. Тест не может ни подставить вещи,
     * ни узнать, какие письма ушли, ни выбрать «сегодня». Без швов он только упадёт.
     */
    @Test
    //@Disabled("Нет швов: run() ходит в базу и в сеть. Снимите отметку, когда тест сможет пройти")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        RentalSource rentals = ()-> List.of(
                rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 11), 15000, 100000)
        );

        SpyMailer mailer = new SpyMailer();

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(1);

        assertThat(mailer.sent).containsExactly(
                new Letter("anna@example.ru", "Завтра последний день: верните «Палатка» до 11.12.2026.")
        );
    }

    @Test
    void просрочкаОграничиваетсяЗалогом(Clock clock) {
        RentalSource rentals = () -> List.of(
                rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 7), 15000, 30000)
        );

        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isEqualTo(1);

        verify(mailer).send(
                "anna@example.ru",
                "Просрочка 3 дн. по «Палатка»: штраф 300.00 руб. Залог удержан полностью."
        );
        verifyNoMoreInteractions(mailer);
    }

    @Test
    void вещиСоСрокомБолееОдногоДняНеТребуютНапоминания(Clock clock) {
        RentalSource rentals = () -> List.of(
                rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 12), 15000, 100000)
        );

        Mailer mailer = mock(Mailer.class);

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThat(reminder.run()).isZero();

        verifyNoInteractions(mailer);
    }

    @Test
    void приОшибкеОтправкиОстальныеПисьмаНеОтправляются(Clock clock) {
        RentalSource rentals = () -> List.of(
                rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 10), 15000, 100000),
                rental("Спальник", "ivan@example.ru", LocalDate.of(2026, 12, 10), 15000, 100000)
        );

        Mailer mailer = mock(Mailer.class);
        RuntimeException failure = new RuntimeException("SMTP недоступен");

        doThrow(failure).when(mailer).send(anyString(), anyString());

        ReturnReminder reminder = new ReturnReminder(clock, rentals, mailer);

        assertThatThrownBy(reminder::run)
                .isSameAs(failure);

        verify(mailer, times(1)).send(anyString(), anyString());
    }
}
