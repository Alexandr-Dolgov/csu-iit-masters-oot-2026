package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockExtensionTest {
    @Test
    void аннотация_класса_даёт_часы(Clock clock) {
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(clock.instant().toString()).isEqualTo("2026-12-10T05:00:00Z");
    }

    @Test
    @FixedClock("2026-12-11T10:00:00+05:00")
    void аннотация_метода_важнее_класса(Clock clock) {
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 11));
    }

    @Test
    void без_аннотации_понятная_ошибка() {
        FixedClockExtension extension = new FixedClockExtension();
        ExtensionContext context = mock(ExtensionContext.class);
        when(context.getTestMethod()).thenReturn(Optional.empty());
        when(context.getTestClass()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> extension.resolveParameter(
                mock(ParameterContext.class), context))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }
}
