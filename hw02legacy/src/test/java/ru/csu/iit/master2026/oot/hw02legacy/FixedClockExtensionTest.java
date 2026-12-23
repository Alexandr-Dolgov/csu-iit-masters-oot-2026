package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockExtensionTest {

    @Test
    void аннотация_на_классе_останавливает_часы(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T10:00:00+05:00"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.of("+05:00"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    @FixedClock("2027-01-01T00:00:00+05:00")
    void аннотация_на_методе_важнее_класса(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2027-01-01T00:00:00+05:00"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    @FixedClock("2026-12-10T00:30:00+05:00")
    void смещение_сохраняется_и_дата_берётся_по_нему(Clock clock) {
        // В UTC это ещё 9 декабря, в +05:00 — уже 10-е.
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-09T19:30:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.of("+05:00"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void без_аннотации_ошибка_объясняет_что_делать() throws Exception {
        FixedClockExtension extension = new FixedClockExtension();
        ExtensionContext context = mock(ExtensionContext.class);
        ParameterContext parameter = mock(ParameterContext.class);
        Method method = NoAnnotation.class.getDeclaredMethod("тест");
        when(context.getTestMethod()).thenReturn(Optional.of(method));
        doReturn(NoAnnotation.class).when(context).getRequiredTestClass();

        assertThatThrownBy(() -> extension.resolveParameter(parameter, context))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }

    static class NoAnnotation {

        void тест() {
        }
    }
}
