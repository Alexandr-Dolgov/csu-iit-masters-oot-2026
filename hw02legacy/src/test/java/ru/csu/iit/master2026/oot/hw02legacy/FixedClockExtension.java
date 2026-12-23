package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

import java.lang.reflect.AnnotatedElement;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Расширение JUnit: подставляет в параметр {@code Clock} остановленные часы из {@link FixedClock}.
 * Между вызовами помнить нечего — момент каждый раз читается из аннотации, поэтому Store не нужен.
 */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        String value = find(parameter.getDeclaringExecutable(), context)
                .orElseThrow(() -> new ParameterResolutionException(
                        "Для параметра Clock нужна аннотация @FixedClock(\"2026-12-10T10:00:00+05:00\") "
                                + "на методе или на классе теста: " + parameter.getDeclaringExecutable()))
                .value();
        try {
            OffsetDateTime moment = OffsetDateTime.parse(value);
            return Clock.fixed(moment.toInstant(), moment.getOffset());
        } catch (DateTimeParseException e) {
            throw new ParameterResolutionException(
                    "@FixedClock ждёт момент со смещением, например 2026-12-10T10:00:00+05:00, а получила: " + value, e);
        }
    }

    /** Сначала метод, потом класс теста, потом внешние классы — для @Nested. */
    private static Optional<FixedClock> find(AnnotatedElement method, ExtensionContext context) {
        Optional<FixedClock> found = AnnotationSupport.findAnnotation(method, FixedClock.class);
        for (Optional<ExtensionContext> c = Optional.of(context); found.isEmpty() && c.isPresent();
                c = c.get().getParent()) {
            found = c.get().getTestClass().flatMap(type -> AnnotationSupport.findAnnotation(type, FixedClock.class));
        }
        return found;
    }
}
