package ru.csu.iit.master2026.oot.class06base.seams;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeamsTest {

    private final List<Invoice> invoices = List.of(
            new Invoice("INV-1", "anna@example.ru", 3490),
            new Invoice("INV-2", "boris@example.ru", 0));

    /** Подкласс только для теста: тот же run, отправка — в список. */
    static class TestingBillingJob extends BillingJob {

        final List<String> sent = new ArrayList<>();

        @Override
        protected void send(String to, String text) {
            sent.add(to + ": " + text);
        }
    }

    @Test
    void подкласс_переопределяет_отправку_правила_проверяются() {
        TestingBillingJob job = new TestingBillingJob();

        assertThat(job.run(invoices)).isEqualTo(1);
        assertThat(job.sent).containsExactly("anna@example.ru: Счёт INV-1: 3490 руб.");
    }

    @Test
    void без_подкласса_по_прежнему_сеть() {
        assertThatThrownBy(() -> new BillingJob().run(invoices))
                .isInstanceOf(IllegalStateException.class);
    }
}
