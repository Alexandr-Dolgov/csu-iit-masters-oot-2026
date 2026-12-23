package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Остановленные часы для параметра {@code Clock} теста.
 * Момент и смещение — в формате ISO, например {@code "2026-12-10T10:00:00+05:00"}.
 * Аннотация на методе важнее аннотации на классе.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
@ExtendWith(FixedClockExtension.class)
public @interface FixedClock {

    String value();
}
