package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * Расширение JUnit 5: подставляет остановленные часы {@link Clock} в параметр теста
 * из аннотации {@link FixedClock} на методе или классе теста (метод приоритетнее класса).
 */
public final class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        FixedClock annotation = extensionContext.getTestMethod()
                .map(method -> method.getAnnotation(FixedClock.class))
                .or(() -> extensionContext.getTestClass()
                        .map(clazz -> clazz.getAnnotation(FixedClock.class)))
                .orElseThrow(() -> new ParameterResolutionException(
                        "Аннотация @FixedClock не найдена ни на методе, ни на классе теста"));

        OffsetDateTime dateTime = OffsetDateTime.parse(annotation.value());
        return Clock.fixed(dateTime.toInstant(), dateTime.getOffset());
    }
}
