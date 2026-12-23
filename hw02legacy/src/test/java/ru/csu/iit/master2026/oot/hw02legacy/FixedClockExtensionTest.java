package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Проверки расширения {@link FixedClockExtension} и аннотации {@link FixedClock}. */
@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockExtensionTest {

    @Test
    void часы_берутся_с_класса(Clock clock) {
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Test
    @FixedClock("2026-12-11T10:00:00+05:00")
    void аннотация_метода_важнее_аннотации_класса(Clock clock) {
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 11));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Nested
    class Без_аннотации {

        @SuppressWarnings("unused")
        private static class NoAnnotation {

            void test(Clock clock) {
            }
        }

        @Test
        void параметр_clock_без_аннотации_даёт_понятную_ошибку() throws NoSuchMethodException {
            Method method = NoAnnotation.class.getDeclaredMethod("test", Clock.class);
            ParameterContext parameter = mock(ParameterContext.class);
            when(parameter.getParameter()).thenReturn(method.getParameters()[0]);
            ExtensionContext context = mock(ExtensionContext.class);
            when(context.getTestMethod()).thenReturn(Optional.of(method));
            when(context.getTestClass()).thenReturn(Optional.of(NoAnnotation.class));

            FixedClockExtension extension = new FixedClockExtension();

            assertThat(extension.supportsParameter(parameter, context)).isTrue();
            ParameterResolutionException error = catchThrowableOfType(
                    () -> extension.resolveParameter(parameter, context),
                    ParameterResolutionException.class);
            assertThat(error).hasMessageContaining("@FixedClock");
        }
    }
}
