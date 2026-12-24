package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class RetryingNotifierTest {

    @Test
    void повторяет_отправку_до_успеха() {
        int[] calls = {0};

        Notifier unreliable = new Notifier() {

            @Override
            public void orderPlaced(
                    ru.csu.iit.master2026.oot.hw02orderflow.domain.Order order) {
                calls[0]++;
                if (calls[0] < 3) {
                    throw new NotificationFailedException("Сбой", new RuntimeException("Тестовая ошибка"));
                }
            }

            @Override
            public void orderPaid(
                    ru.csu.iit.master2026.oot.hw02orderflow.domain.Order order) {
            }

            @Override
            public void orderShipped(
                    ru.csu.iit.master2026.oot.hw02orderflow.domain.Order order) {
            }

            @Override
            public void orderCancelled(
                    ru.csu.iit.master2026.oot.hw02orderflow.domain.Order order,
                    ru.csu.iit.master2026.oot.hw02orderflow.domain.Money refund) {
            }
        };

        Notifier notifier = new RetryingNotifier(unreliable, 3);

        notifier.orderPlaced(null);

        assertThat(calls[0]).isEqualTo(3);
    }
}
