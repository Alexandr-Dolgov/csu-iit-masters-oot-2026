package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class FixedClockExtensionTest {

    @Test
    void missingAnnotationExplainsHowToSupplyTime() {
        var extension = new FixedClockExtension();
        var context = mock(ExtensionContext.class);
        assertThatThrownBy(() -> extension.resolveParameter(null, context))
                .isInstanceOf(ParameterResolutionException.class).hasMessageContaining("@FixedClock");
    }
}
