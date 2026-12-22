package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.junit.platform.commons.support.AnnotationSupport;

import java.time.Clock;
import java.time.OffsetDateTime;

/**
 * Подставляет в параметр {@link Clock} остановленные часы из {@link FixedClock}.
 *
 * <p>Расширение не хранит состояние между тестами, поэтому {@code ExtensionContext.Store} и
 * колбэки before/after здесь не нужны: часы вычисляются из аннотации в момент разрешения параметра.
 */
public final class FixedClockExtension implements ParameterResolver {

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        return parameterContext.getParameter().getType() == Clock.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
        FixedClock fixedClock = AnnotationSupport.findAnnotation(extensionContext.getTestMethod(), FixedClock.class)
                .or(() -> AnnotationSupport.findAnnotation(extensionContext.getRequiredTestClass(), FixedClock.class))
                .orElseThrow(() -> new ParameterResolutionException(
                        "Для параметра Clock нужна аннотация @FixedClock на методе или классе теста"));

        OffsetDateTime moment = OffsetDateTime.parse(fixedClock.value());
        return Clock.fixed(moment.toInstant(), moment.getOffset());
    }
}
