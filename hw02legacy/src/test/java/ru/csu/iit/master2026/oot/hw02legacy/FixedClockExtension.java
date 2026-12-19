package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;

import static org.junit.platform.commons.support.AnnotationSupport.findAnnotation;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Clock resolveParameter(ParameterContext parameter, ExtensionContext context) {
        FixedClock annotation = findAnnotation(context.getTestMethod(), FixedClock.class)
                .or(() -> findAnnotation(context.getTestClass(), FixedClock.class))
                .orElseThrow(() -> new ParameterResolutionException("Для параметра Clock нужна аннотация @FixedClock"));
        OffsetDateTime time = OffsetDateTime.parse(annotation.value());
        return Clock.fixed(time.toInstant(), time.getOffset());
    }
}
