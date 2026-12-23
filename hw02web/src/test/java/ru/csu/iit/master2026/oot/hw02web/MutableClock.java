package ru.csu.iit.master2026.oot.hw02web;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Стрелки двигает тест: внутри всегда остановленные часы {@code Clock.fixed}. */
final class MutableClock extends Clock {

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");

    private Clock fixed;

    MutableClock(String time) {
        set(time);
    }

    /** @param time время 10 декабря 2026 по Челябинску, например {@code 10:00:45} */
    void set(String time) {
        fixed = Clock.fixed(Instant.parse("2026-12-10T" + time + "+05:00"), CHELYABINSK);
    }

    @Override
    public ZoneId getZone() {
        return fixed.getZone();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return fixed.withZone(zone);
    }

    @Override
    public Instant instant() {
        return fixed.instant();
    }
}
