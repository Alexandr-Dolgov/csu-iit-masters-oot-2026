package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Clock resolveParameter(ParameterContext parameter, ExtensionContext context) {
        FixedClock annotation = context.getTestMethod()
                .map(method -> method.getAnnotation(FixedClock.class))
                .or(() -> context.getTestClass().map(type -> type.getAnnotation(FixedClock.class)))
                .orElseThrow(() -> new ParameterResolutionException(
                        "Для параметра Clock укажите @FixedClock на методе или классе теста"));
        try {
            OffsetDateTime time = OffsetDateTime.parse(annotation.value());
            return Clock.fixed(time.toInstant(), time.getOffset());
        } catch (DateTimeParseException e) {
            throw new ParameterResolutionException(
                    "В @FixedClock ожидается дата и время со смещением, например 2026-12-10T10:00:00+05:00. "
                            + "Получено: " + annotation.value(), e);
        }
    }
}
