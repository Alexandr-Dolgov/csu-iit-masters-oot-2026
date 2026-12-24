package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockExtensionTest {

    @Test
    void часы_с_класса(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Test
    @FixedClock("2026-12-15T10:00:00+05:00")
    void аннотация_метода_важнее_класса(Clock clock) {
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    @ExtendWith(FixedClockExtension.class)
    void без_аннотации_понятная_ошибка() throws Exception {
        FixedClockExtension extension = new FixedClockExtension();
        ParameterContext parameter = mock(ParameterContext.class);
        Parameter clockParameter = ClockOnly.class.getDeclaredMethod("needsClock", Clock.class)
                .getParameters()[0];
        when(parameter.getParameter()).thenReturn(clockParameter);

        ExtensionContext context = mock(ExtensionContext.class);
        when(context.getTestMethod()).thenReturn(Optional.of(
                ClockOnly.class.getDeclaredMethod("needsClock", Clock.class)));
        when(context.getTestClass()).thenReturn(Optional.of(ClockOnly.class));

        assertThat(extension.supportsParameter(parameter, context)).isTrue();
        assertThatThrownBy(() -> extension.resolveParameter(parameter, context))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }

    static final class ClockOnly {
        void needsClock(Clock clock) {
        }
    }
}
