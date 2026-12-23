package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Clock resolveParameter(ParameterContext parameter, ExtensionContext context) {
        FixedClock annotation = context.getRequiredTestMethod().getAnnotation(FixedClock.class);
        if (annotation == null) {
            annotation = context.getRequiredTestClass().getAnnotation(FixedClock.class);
        }
        if (annotation == null) {
            throw new ParameterResolutionException("Укажите @FixedClock на тестовом методе или классе");
        }

        OffsetDateTime time = OffsetDateTime.parse(annotation.value());
        return Clock.fixed(time.toInstant(), time.getOffset());
    }
}
