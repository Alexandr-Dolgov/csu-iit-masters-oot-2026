package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ReturnReminderMissingAnnotationTest {

    @Test
    void отсутствие_аннотации_вызывает_ошибку() {
        FixedClockExtension extension = new FixedClockExtension();
        ParameterContext parameterContext = mock(ParameterContext.class);
        ExtensionContext extensionContext = mock(ExtensionContext.class);
        when(extensionContext.getElement()).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> extension.resolveParameter(parameterContext, extensionContext))
                .isInstanceOf(ParameterResolutionException.class)
                .hasMessageContaining("@FixedClock");
    }
}
