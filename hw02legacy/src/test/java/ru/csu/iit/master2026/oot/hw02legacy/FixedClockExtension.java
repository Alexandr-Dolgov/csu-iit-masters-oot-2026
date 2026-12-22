package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(
            ParameterContext parameterContext,
            ExtensionContext extensionContext
    ) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(
            ParameterContext parameterContext,
            ExtensionContext extensionContext
    ) {
        FixedClock annotation = extensionContext.getTestMethod()
                .map(method -> method.getAnnotation(FixedClock.class))
                .orElse(null);

        if (annotation == null) {
            annotation = extensionContext.getTestClass()
                    .map(type -> type.getAnnotation(FixedClock.class))
                    .orElse(null);
        }

        if (annotation == null) {
            throw new ParameterResolutionException(
                    "Для параметра Clock требуется аннотация @FixedClock"
            );
        }

        OffsetDateTime dateTime =
                OffsetDateTime.parse(annotation.value());

        return Clock.fixed(
                dateTime.toInstant(),
                dateTime.getOffset()
        );
    }
}