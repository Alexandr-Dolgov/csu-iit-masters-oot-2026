package ru.csu.iit.master2026.oot.hw02orderflow;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Стрелки двигает тест: внутри всегда остановленные часы {@code Clock.fixed} по Челябинску. */
public final class MovableClock extends Clock {

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");

    private Clock fixed;

    /** @param moment например {@code 2026-12-10T10:00:00} */
    public MovableClock(String moment) {
        moveTo(moment);
    }

    public void moveTo(String moment) {
        fixed = Clock.fixed(Instant.parse(moment + "+05:00"), CHELYABINSK);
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
