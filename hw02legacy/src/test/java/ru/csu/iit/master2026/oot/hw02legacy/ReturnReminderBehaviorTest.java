package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@FixedClock("2026-12-14T00:30:00+05:00")
class ReturnReminderBehaviorTest {

    private static final String EMAIL = "anna@example.ru";

    @Test
    void sendsOnlyDueRemindersAndCapsTheFine(Clock clock) {
        LocalDate today = LocalDate.of(2026, 12, 14);
        RentalSource rentals = () -> List.of(rental(today.plusDays(2)), rental(today.plusDays(1)),
                rental(today), rental(today.minusDays(3)), rental(today.minusDays(4)));
        var mailer = new RecordingMailer();

        assertThat(new ReturnReminder(clock, rentals, mailer).run()).isEqualTo(4);
        assertThat(mailer.messages).containsExactly(
                new Message(EMAIL, "Завтра последний день: верните «Палатка» до 15.12.2026."),
                new Message(EMAIL, "Сегодня последний день: верните «Палатка»."),
                new Message(EMAIL, "Просрочка 3 дн. по «Палатка»: штраф 450.00 руб."),
                new Message(EMAIL, "Просрочка 4 дн. по «Палатка»: штраф 500.00 руб. Залог удержан полностью."));
    }

    @Test
    @FixedClock("2026-12-15T00:00:00+03:00")
    void usesMethodClockAndStopsOnMailFailure(Clock clock) {
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(3));
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-14T21:00:00Z"));
        LocalDate due = LocalDate.of(2026, 12, 15);
        RentalSource rentals = () -> List.of(rental(due), rental(due.plusDays(1)));
        Mailer mailer = mock(Mailer.class);
        var failure = new IllegalStateException("Нет связи");
        String text = "Сегодня последний день: верните «Палатка».";
        doThrow(failure).when(mailer).send(EMAIL, text);

        assertThatThrownBy(() -> new ReturnReminder(clock, rentals, mailer).run()).isSameAs(failure);
        verify(mailer).send(EMAIL, text);
        verifyNoMoreInteractions(mailer);
    }

    @Test
    void reportsMissingAnnotation() {
        var context = mock(ExtensionContext.class);
        when(context.getTestMethod()).thenReturn(Optional.empty());
        when(context.getTestClass()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new FixedClockExtension().resolveParameter(null, context))
                .isInstanceOf(ParameterResolutionException.class).hasMessageContaining("@FixedClock");
    }

    private static Rental rental(LocalDate due) {
        return new Rental("Палатка", EMAIL, due, 15_000, 50_000);
    }

    private record Message(String to, String text) {
    }

    private static class RecordingMailer implements Mailer {

        private final List<Message> messages = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            messages.add(new Message(to, text));
        }
    }
}
