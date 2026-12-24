package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

/** Расширение JUnit для разрешения параметра {@link Clock} на основе аннотации {@link FixedClock}. */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) throws ParameterResolutionException {
        return parameterContext.getParameter().getType().equals(Clock.class);
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) throws ParameterResolutionException {
        FixedClock annotation = findAnnotation(extensionContext);

        if (annotation == null || annotation.value().isEmpty()) {
            throw new ParameterResolutionException("Аннотация @FixedClock отсутствует или не содержит значения для метода или класса теста");
        }

        try {
            OffsetDateTime odt = OffsetDateTime.parse(annotation.value());
            Instant instant = odt.toInstant();
            return Clock.fixed(instant, odt.getOffset());
        } catch (Exception e) {
            throw new ParameterResolutionException("Не удалось разобрать значение @FixedClock: " + annotation.value(), e);
        }
    }

    private FixedClock findAnnotation(ExtensionContext context) {
        Optional<FixedClock> methodAnnotation = context.getTestMethod()
                .map(m -> m.getAnnotation(FixedClock.class));
        if (methodAnnotation.isPresent()) {
            return methodAnnotation.get();
        }
        Optional<FixedClock> classAnnotation = context.getTestClass()
                .map(c -> c.getAnnotation(FixedClock.class));
        if (classAnnotation.isPresent()) {
            return classAnnotation.get();
        }
        return null;
    }
}
