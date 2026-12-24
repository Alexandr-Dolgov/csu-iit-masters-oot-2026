package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.time.Clock;
import java.time.OffsetDateTime;

public class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        FixedClock annotation = parameterContext.getParameter().getDeclaringExecutable().getAnnotation(FixedClock.class);

        if (annotation == null) {
            annotation = extensionContext.getRequiredTestClass().getAnnotation(FixedClock.class);
        }

        if (annotation == null) {
            throw new ParameterResolutionException("Для параметра Clock необходимо указать @FixedClock на методе или классе теста");
        }

        OffsetDateTime dateTime = OffsetDateTime.parse(annotation.value());

        return Clock.fixed(dateTime.toInstant(), dateTime.getOffset());
    }
}
