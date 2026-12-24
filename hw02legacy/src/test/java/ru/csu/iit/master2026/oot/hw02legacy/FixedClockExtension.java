package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

import java.time.Clock;
import java.time.OffsetDateTime;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(
            ParameterContext parameter,
            ExtensionContext context) {

        return parameter.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(
            ParameterContext parameter,
            ExtensionContext context) {

        FixedClock annotation = context.getElement()
                .flatMap(element -> AnnotationSupport.findAnnotation(
                        element, FixedClock.class))
                .or(() -> context.getTestClass()
                        .flatMap(type -> AnnotationSupport.findAnnotation(type, FixedClock.class)))
                .orElseThrow(() -> new ParameterResolutionException("Для параметра Clock нужна аннотация @FixedClock"));

        OffsetDateTime date = OffsetDateTime.parse(annotation.value());

        return Clock.fixed(
                date.toInstant(),
                date.getOffset()
        );
    }
}