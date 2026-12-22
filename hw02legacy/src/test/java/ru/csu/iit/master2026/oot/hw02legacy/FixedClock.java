package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Остановленные часы для теста: {@code @FixedClock("2026-12-10T10:00:00+05:00")}.
 * Можно ставить на метод или на класс; аннотация на методе важнее.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@ExtendWith(FixedClockExtension.class)
public @interface FixedClock {

    /** Момент времени в ISO-8601 со смещением, например {@code 2026-12-10T10:00:00+05:00}. */
    String value();
}
