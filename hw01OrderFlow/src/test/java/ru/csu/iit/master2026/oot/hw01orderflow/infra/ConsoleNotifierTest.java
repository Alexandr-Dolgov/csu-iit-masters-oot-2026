package ru.csu.iit.master2026.oot.hw01orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.app.PlaceOrder;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class ConsoleNotifierTest {

    @Test
    void доставка_в_день_заказа_обещает_сегодня() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                    new Email("anna@example.ru"), "+79000000001");
            new PlaceOrder(new InMemoryOrderRepository(), new ConsoleNotifier()).place(
                    Order.builder()
                            .customer(anna)
                            .item("Кружка", 1, rubles(350))
                            .delivery(new SameDayDelivery()));

            assertThat(buffer.toString(StandardCharsets.UTF_8)).isEqualTo(
                    "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 1250.00 руб. "
                            + "Экспресс-доставка: привезём сегодня." + System.lineSeparator());
        } finally {
            System.setOut(original);
        }
    }
}
