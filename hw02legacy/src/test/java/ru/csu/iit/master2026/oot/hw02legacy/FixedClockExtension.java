package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(
            ParameterContext parameterContext,
            ExtensionContext extensionContext
    ) throws ParameterResolutionException {
        return parameterContext.getParameter().getType().equals(Clock.class);
    }

    @Override
    public Object resolveParameter(
            ParameterContext parameterContext,
            ExtensionContext extensionContext
    ) throws ParameterResolutionException {
        FixedClock annotation = extensionContext.getTestMethod().flatMap(m -> AnnotationSupport.findAnnotation(m, FixedClock.class))
                .orElseGet(() -> extensionContext.getTestClass()
                        .flatMap(c -> AnnotationSupport.findAnnotation(c, FixedClock.class))
                        .orElse(null));

        if (annotation == null) {
            throw new ParameterResolutionException(
                    "Параметр Clock требует аннотацию @FixedClock на методе или тестовом классе");
        }

        try {
            OffsetDateTime odt = OffsetDateTime.parse(annotation.value());
            return Clock.fixed(odt.toInstant(), odt.toZonedDateTime().getZone());
        } catch (DateTimeParseException e) {
            throw new ParameterResolutionException(
                    "Некорректный формат даты-времени в @FixedClock: " + annotation.value(), e);
        }
    }
}
