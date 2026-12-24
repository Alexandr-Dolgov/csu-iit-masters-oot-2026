package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@FixedClock("2026-01-01T00:00:00+00:00")
class ReturnReminderClassLevelTest {

    @Test
    @FixedClock("2026-12-10T12:00:00+03:00")
    void приоритет_аннотации_метода_над_классом(Clock clock) {
        OffsetDateTime expectedOdt = OffsetDateTime.parse("2026-12-10T12:00:00+03:00");
        assertThat(clock.instant()).isEqualTo(expectedOdt.toInstant());
        assertThat(clock.getZone()).isEqualTo(expectedOdt.toZonedDateTime().getZone());
    }

    @Test
    void использование_аннотации_класса_если_на_методе_нет(Clock clock) {
        OffsetDateTime expectedOdt = OffsetDateTime.parse("2026-01-01T00:00:00+00:00");
        assertThat(clock.instant()).isEqualTo(expectedOdt.toInstant());
        assertThat(clock.getZone()).isEqualTo(expectedOdt.toZonedDateTime().getZone());
    }
}
