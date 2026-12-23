package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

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
    void аннотация_класса_задаёт_момент_и_смещение(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Test
    @FixedClock("2027-01-01T00:15:00+03:00")
    void аннотация_метода_важнее_аннотации_класса(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-31T21:15:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(3));
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void расширение_не_перехватывает_другие_параметры(TestInfo info, Clock clock) {
        assertThat(info.getTestClass()).contains(FixedClockExtensionTest.class);
        assertThat(LocalDate.now(clock)).isEqualTo(LocalDate.of(2026, 12, 10));
    }

    @Test
    void без_аннотации_расширение_подсказывает_где_её_указать() {
        ExtensionContext context = mock(ExtensionContext.class);
        ParameterContext parameter = mock(ParameterContext.class);

        assertThatThrownBy(() -> new FixedClockExtension().resolveParameter(parameter, context))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }

    @FixedClock("2026-12-10T10:00:00")
    private void timeWithoutOffset() {
    }

    @Test
    void дата_без_смещения_отклоняется() throws NoSuchMethodException {
        ExtensionContext context = mock(ExtensionContext.class);
        ParameterContext parameter = mock(ParameterContext.class);
        when(context.getTestMethod()).thenReturn(Optional.of(getClass().getDeclaredMethod("timeWithoutOffset")));

        assertThatThrownBy(() -> new FixedClockExtension().resolveParameter(parameter, context))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock")
                .hasMessageContaining("2026-12-10T10:00:00");
    }
}
