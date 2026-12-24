package ru.csu.iit.master2026.oot.hw02legacy;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Аннотация для подмены часов в тесте. */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface FixedClock {
    /** ISO-дата/время, например "2026-12-10T10:00:00+05:00". */
    String value();
}