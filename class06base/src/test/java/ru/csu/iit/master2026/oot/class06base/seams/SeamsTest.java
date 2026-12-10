package ru.csu.iit.master2026.oot.class06base.seams;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SeamsTest {

    private final List<Invoice> invoices = List.of(
            new Invoice("INV-1", "anna@example.ru", 3490),
            new Invoice("INV-2", "boris@example.ru", 0));

    @Test
    void legacy_без_шва_тест_упирается_в_сеть() {
        // Проверить хотим правило «нулевые счета не отправляются».
        // Но new SmtpClient внутри run: подменить почту негде
        assertThatThrownBy(() -> new BillingJob().run(invoices))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Нет соединения с smtp.shop.example:25");
    }
}
