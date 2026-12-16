package ru.csu.iit.master2026.oot.hw02legacy;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReturnReminderTest {

    /**
     * Бомба: внутри run() — сегодняшняя дата, база и почта. Тест не может ни подставить вещи,
     * ни узнать, какие письма ушли, ни выбрать «сегодня». Без швов он только упадёт.
     */
    @Test
    @Disabled("Нет швов: run() ходит в базу и в сеть. Снимите отметку, когда тест сможет пройти")
    void вещь_со_сроком_завтра_одно_напоминание() {
        assertThat(new ReturnReminder().run()).isEqualTo(1);
    }
}
