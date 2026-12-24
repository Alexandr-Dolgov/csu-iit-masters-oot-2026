package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.time.Clock;

@Disabled("Проверка отсутствия @FixedClock выполняется вручную")
@ExtendWith(FixedClockExtension.class)
class FixedClockMissingAnnotationTest {

    @Test
    void без_аннотации_возникает_понятная_ошибка(Clock clock) {
    }
}