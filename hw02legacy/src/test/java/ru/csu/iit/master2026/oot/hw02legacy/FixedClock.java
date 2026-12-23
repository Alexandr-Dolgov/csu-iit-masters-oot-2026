package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Параметр теста {@code Clock clock} получит часы, остановленные на этом моменте, например
 * {@code @FixedClock("2026-12-10T10:00:00+05:00")}. Аннотация на методе важнее, чем на классе.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(FixedClockExtension.class)
public @interface FixedClock {

    /** Момент со смещением, ISO-8601. */
    String value();
}
