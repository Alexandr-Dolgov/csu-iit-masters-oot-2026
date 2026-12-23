package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * Расширение JUnit: подставляет параметру {@code Clock} остановленные часы из {@link FixedClock}.
 * Момент и смещение берёт из строки аннотации; аннотация метода важнее аннотации класса.
 */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        FixedClock fixedClock = findAnnotation(context);
        if (fixedClock == null) {
            throw new ParameterResolutionException(
                    "Параметр Clock требует аннотации @FixedClock с моментом времени, например @FixedClock(\"2026-12-10T10:00:00+05:00\")");
        }

        OffsetDateTime moment = OffsetDateTime.parse(fixedClock.value());

        return Clock.fixed(moment.toInstant(), moment.getOffset());
    }

    private static FixedClock findAnnotation(ExtensionContext context) {
        Method method = context.getTestMethod().orElse(null);
        if (method != null) {
            FixedClock onMethod = method.getAnnotation(FixedClock.class);
            if (onMethod != null) {
                return onMethod;
            }
        }

        Class<?> testClass = context.getTestClass().orElse(null);
        if (testClass != null) {
            return testClass.getAnnotation(FixedClock.class);
        }

        return null;
    }
}
