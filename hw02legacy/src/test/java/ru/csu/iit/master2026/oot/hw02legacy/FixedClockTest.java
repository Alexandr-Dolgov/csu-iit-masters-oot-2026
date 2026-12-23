package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockTest {

    @Test
    void момент_и_смещение_с_класса(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(5));
    }

    @Test
    @FixedClock("2027-01-01T00:00:00+03:00")
    void аннотация_на_методе_важнее(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-31T21:00:00Z"));
        assertThat(clock.getZone()).isEqualTo(ZoneOffset.ofHours(3));
    }

    @Nested
    class Вложенный {
        @Test
        void берёт_часы_внешнего_класса(Clock clock) {
            assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-10T05:00:00Z"));
        }
    }
}
