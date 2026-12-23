package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class MessageTemplatesTest {

    private final OrderId id = new OrderId("ORD-1");

    @Test
    void русское_семейство_даёт_прежние_тексты_и_формат_денег() {
        MessageTemplates templates = new RuTemplates();

        assertThat(templates.moneyFormat().format(rubles(3490))).isEqualTo("3490.00 руб.");
        assertThat(templates.phrases().orderPlaced("Анна", id, "3490.00 руб."))
                .isEqualTo("Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.");
        assertThat(templates.phrases().expressSuffix())
                .isEqualTo(" Экспресс-доставка: привезём завтра.");
        assertThat(templates.phrases().orderPaid(id)).isEqualTo("Заказ ORD-1 оплачен");
        assertThat(templates.phrases().orderShipped(id, 1))
                .isEqualTo("Заказ ORD-1 передан в доставку, срок 1 дн.");
        assertThat(templates.phrases().orderCancelled(id)).isEqualTo("Заказ ORD-1 отменён");
    }

    @Test
    void английское_семейство_даёт_английские_тексты_и_формат_RUB() {
        MessageTemplates templates = new EnTemplates();

        assertThat(templates.moneyFormat().format(rubles(3490))).isEqualTo("RUB 3490.00");
        assertThat(templates.phrases().orderPlaced("Anna", id, "RUB 3490.00"))
                .isEqualTo("Anna, order ORD-1 placed. Total: RUB 3490.00");
        assertThat(templates.phrases().expressSuffix())
                .isEqualTo(" Express delivery: tomorrow.");
        assertThat(templates.phrases().orderPaid(id)).isEqualTo("Order ORD-1 paid");
        assertThat(templates.phrases().orderShipped(id, 1))
                .isEqualTo("Order ORD-1 shipped, 1 day(s)");
        assertThat(templates.phrases().orderCancelled(id)).isEqualTo("Order ORD-1 cancelled");
    }

    @Test
    void английский_формат_денег_не_содержит_русскую_валюту() {
        MessageTemplates templates = new EnTemplates();

        assertThat(templates.moneyFormat().format(rubles(65490))).isEqualTo("RUB 65490.00");
        assertThat(templates.moneyFormat().format(new Money(349_099))).isEqualTo("RUB 3490.99");
        assertThat(templates.moneyFormat().format(new Money(5))).isEqualTo("RUB 0.05");
        assertThat(templates.moneyFormat().format(rubles(0))).isEqualTo("RUB 0.00");
    }
}
