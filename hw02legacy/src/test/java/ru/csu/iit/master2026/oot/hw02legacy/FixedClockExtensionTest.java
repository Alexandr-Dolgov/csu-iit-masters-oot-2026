package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;

@FixedClock("2026-12-10T10:00:00+05:00")
class FixedClockExtensionTest {

    @Test
    @FixedClock("2026-12-15T12:00:00+03:00")
    void часы_передаются_из_аннотации_класс(Clock clock) {
        assertThat(clock.instant()).isEqualTo(Instant.parse("2026-12-15T09:00:00Z"));
    }
}
