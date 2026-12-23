package ru.csu.iit.master2026.oot.class06base.extension;

import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Составная аннотация: {@code @CaptureOutput} на классе теста — то же, что {@code @ExtendWith(...)}. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(CapturedOutputExtension.class)
public @interface CaptureOutput {
}
