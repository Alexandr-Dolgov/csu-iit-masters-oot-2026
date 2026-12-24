package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext,
                                     ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext,
                                   ExtensionContext extensionContext) {
        String value = findValue(extensionContext)
                .orElseThrow(() -> new ParameterResolutionException(
                        "Для параметра Clock нужна аннотация @FixedClock на методе или классе теста"));
        try {
            OffsetDateTime moment = OffsetDateTime.parse(value);
            return Clock.fixed(moment.toInstant(), moment.getOffset());
        } catch (DateTimeParseException e) {
            throw new ParameterResolutionException(
                    "Неверный формат даты в @FixedClock: " + value, e);
        }
    }

    private Optional<String> findValue(ExtensionContext context) {
        Optional<String> onMethod = context.getTestMethod()
                .map(m -> m.getAnnotation(FixedClock.class))
                .map(FixedClock::value);
        if (onMethod.isPresent()) {
            return onMethod;
        }
        return context.getTestClass()
                .map(c -> c.getAnnotation(FixedClock.class))
                .map(FixedClock::value);
    }
}
