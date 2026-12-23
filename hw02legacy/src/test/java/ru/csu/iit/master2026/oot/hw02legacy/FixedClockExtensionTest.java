package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Ошибочное использование: такой тест JUnit уронил бы сам, поэтому расширение вызывается напрямую. */
class FixedClockExtensionTest {

    static class Samples {
        void без_аннотации(Clock clock) {
        }

        @FixedClock("10 декабря")
        void не_момент(Clock clock) {
        }
    }

    private final ParameterContext parameter = mock(ParameterContext.class);
    private final ExtensionContext context = mock(ExtensionContext.class);

    @Test
    void аннотации_нет_понятная_ошибка() {
        assertThatThrownBy(() -> resolve("без_аннотации"))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("нужна аннотация @FixedClock")
                .hasMessageContaining("без_аннотации");
    }

    @Test
    void не_момент_в_аннотации_понятная_ошибка() {
        assertThatThrownBy(() -> resolve("не_момент"))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("10 декабря");
    }

    private Object resolve(String method) throws Exception {
        when(parameter.getDeclaringExecutable()).thenReturn(Samples.class.getDeclaredMethod(method, Clock.class));
        when(context.getTestClass()).thenReturn(Optional.of(Samples.class));
        when(context.getParent()).thenReturn(Optional.empty());
        return new FixedClockExtension().resolveParameter(parameter, context);
    }
}
