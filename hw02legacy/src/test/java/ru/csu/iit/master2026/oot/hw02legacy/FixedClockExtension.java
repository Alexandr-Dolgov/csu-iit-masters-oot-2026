package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/** Расширение JUnit: параметр Clock получает остановленные часы из @FixedClock. */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        Optional<FixedClock> annotation = findAnnotation(extensionContext);
        if (annotation.isEmpty()) {
            throw new ParameterResolutionException(
                    "Нет @FixedClock ни на методе, ни на классе теста");
        }
        String value = annotation.get().value();
        try {
            OffsetDateTime moment = OffsetDateTime.parse(value);
            return Clock.fixed(moment.toInstant(), ZoneId.from(moment.getOffset()));
        } catch (DateTimeParseException e) {
            throw new ParameterResolutionException("Некорректный @FixedClock: " + value, e);
        }
    }

    private Optional<FixedClock> findAnnotation(ExtensionContext context) {
        Optional<FixedClock> onMethod = context.getTestMethod()
                .map(m -> m.getAnnotation(FixedClock.class));
        if (onMethod.isPresent()) {
            return onMethod;
        }
        return context.getTestClass()
                .map(c -> c.getAnnotation(FixedClock.class));
    }
}