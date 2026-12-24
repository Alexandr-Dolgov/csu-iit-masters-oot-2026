package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.AnnotatedElement;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Расширение JUnit: подменяет параметр Clock на остановленные часы из аннотации @FixedClock. */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
            throws ParameterResolutionException {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
            throws ParameterResolutionException {
        FixedClock annotation = findAnnotation(extensionContext);
        if (annotation == null) {
            throw new ParameterResolutionException(
                    "Параметр Clock требует аннотацию @FixedClock на методе или классе");
        }
        return Clock.fixed(Instant.parse(annotation.value()), ZoneId.of("Asia/Yekaterinburg"));
    }

    private FixedClock findAnnotation(ExtensionContext context) {
        // Сначала ищем на методе
        AnnotatedElement method = context.getRequiredTestMethod();
        FixedClock annotation = method.getAnnotation(FixedClock.class);
        if (annotation != null) {
            return annotation;
        }
        // Потом на классе
        AnnotatedElement testClass = context.getRequiredTestClass();
        return testClass.getAnnotation(FixedClock.class);
    }
}