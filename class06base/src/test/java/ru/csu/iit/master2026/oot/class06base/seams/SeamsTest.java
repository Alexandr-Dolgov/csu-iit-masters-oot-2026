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

    @Test
    void почта_через_конструктор_двойник_лямбда() {
        List<String> sent = new ArrayList<>();
        BillingJob job = new BillingJob((to, text) -> sent.add(to + ": " + text));

        assertThat(job.run(invoices)).isEqualTo(1);
        assertThat(sent).containsExactly("anna@example.ru: Счёт INV-1: 3490 руб.");
    }

    @Test
    void старый_конструктор_по_прежнему_с_настоящей_почтой() {
        assertThatThrownBy(() -> new BillingJob().run(invoices))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет соединения с smtp.shop.example:25");
    }
}
