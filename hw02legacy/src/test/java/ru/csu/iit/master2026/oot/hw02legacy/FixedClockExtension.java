package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Подставляет остановленные часы в параметр теста Clock по аннотации @FixedClock. */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        FixedClock annotation = findAnnotation(extensionContext);
        if (annotation == null) {
            throw new ParameterResolutionException(
                    "Параметр Clock требует аннотации @FixedClock на методе или классе теста");
        }
        OffsetDateTime moment = OffsetDateTime.parse(annotation.value());
        return Clock.fixed(moment.toInstant(), ZoneId.from(moment.getOffset()));
    }

    private FixedClock findAnnotation(ExtensionContext context) {
        // Аннотация на методе важнее, чем на классе
        FixedClock onMethod = context.getTestMethod()
                .map(m -> m.getAnnotation(FixedClock.class))
                .orElse(null);
        if (onMethod != null) {
            return onMethod;
        }
        return context.getTestClass()
                .map(c -> c.getAnnotation(FixedClock.class))
                .orElse(null);
    }
}