package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.OffsetDateTime;

/** Подставляет параметр {@link Clock} по {@link FixedClock} на методе или на классе. */
public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        FixedClock annotation = findAnnotation(context);
        if (annotation == null) {
            throw new ParameterResolutionException(
                    "Параметр Clock требует @FixedClock на методе или на классе теста");
        }
        OffsetDateTime moment = OffsetDateTime.parse(annotation.value());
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
        return testClass == null ? null : testClass.getAnnotation(FixedClock.class);
    }
}
