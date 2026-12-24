package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(FixedClockExtension.class)
class ReturnReminderTest {

    /** Заглушка (stub): возвращает заготовленный список вещей. */
    static class StubRentalSource implements RentalSource {
        private final List<Rental> rentals;

        StubRentalSource(List<Rental> rentals) {
            this.rentals = rentals;
        }

        @Override
        public List<Rental> findActive() {
            return rentals;
        }
    }

    /** Шпион (spy): запоминает, какие письма ушли. */
    static class SpyMailer implements Mailer {
        final List<String> sent = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            sent.add(to + ": " + text);
        }
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_завтра_одно_напоминание(Clock clock) {
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 11), 15000, 100000)
        );
        SpyMailer mailer = new SpyMailer();

        int sent = new ReturnReminder(clock, new StubRentalSource(rentals), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                "anna@example.ru: Завтра последний день: верните «Палатка» до 11.12.2026."
        );
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void вещь_со_сроком_сегодня(Clock clock) {
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 10), 15000, 100000)
        );
        SpyMailer mailer = new SpyMailer();

        int sent = new ReturnReminder(clock, new StubRentalSource(rentals), mailer).run();

        assertThat(sent).isEqualTo(1);
        assertThat(mailer.sent).containsExactly(
                "anna@example.ru: Сегодня последний день: верните «Палатка»."
        );
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void просрочка_3_дня_штраф(Clock clock) {
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 7), 15000, 100000)
        );
        SpyMailer mailer = new SpyMailer();

        int sent = new ReturnReminder(clock, new StubRentalSource(rentals), mailer).run();

        assertThat(sent).isEqualTo(1);
        // 3 дня * 15000 = 45000 копеек = 450.00 руб.
        assertThat(mailer.sent).containsExactly(
                "anna@example.ru: Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."
        );
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void штраф_дошёл_до_залога(Clock clock) {
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 3), 15000, 100000)
        );
        SpyMailer mailer = new SpyMailer();

        int sent = new ReturnReminder(clock, new StubRentalSource(rentals), mailer).run();

        assertThat(sent).isEqualTo(1);
        // 7 дней * 15000 = 105000, но залог 100000, поэтому штраф = 100000 = 1000.00 руб.
        assertThat(mailer.sent).containsExactly(
                "anna@example.ru: Просрочка 7 дн. по «Палатка»: штраф 1000.00 руб. Залог удержан полностью."
        );
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void до_срока_больше_дня_письма_нет(Clock clock) {
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 15), 15000, 100000)
        );
        SpyMailer mailer = new SpyMailer();

        int sent = new ReturnReminder(clock, new StubRentalSource(rentals), mailer).run();

        assertThat(sent).isEqualTo(0);
        assertThat(mailer.sent).isEmpty();
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void мок_проверяет_поведение(Clock clock) {
        // Мок (mock): проверяем, что метод вызван с правильными аргументами
        Mailer mockMailer = mock(Mailer.class);
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 11), 15000, 100000)
        );

        new ReturnReminder(clock, new StubRentalSource(rentals), mockMailer).run();

        verify(mockMailer).send(eq("anna@example.ru"), contains("Завтра последний день"));
        verifyNoMoreInteractions(mockMailer);
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void исключение_при_отправке_летит_дальше(Clock clock) {
        Mailer failingMailer = (to, text) -> {
            throw new RuntimeException("Сбой почты");
        };
        List<Rental> rentals = List.of(
                new Rental("Палатка", "anna@example.ru", LocalDate.of(2026, 12, 11), 15000, 100000)
        );

        assertThatThrownBy(() -> new ReturnReminder(clock, new StubRentalSource(rentals), failingMailer).run())
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Сбой почты");
    }

    @Test
    @FixedClock("2026-12-10T10:00:00+05:00")
    void расширение_FixedClock_создаёт_остановленные_часы(Clock clock) {
        // Проверяем, что часы действительно остановлены на указанной дате
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(clock.getZone()).isEqualTo(java.time.ZoneId.of("Asia/Yekaterinburg"));
    }
}