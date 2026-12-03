package ru.csu.iit.master2026.oot.hw01orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Pickup;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.SameDayDelivery;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class ConsoleNotifierTest {

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");
    private final ConsoleNotifier notifier = new ConsoleNotifier();

    @Test
    void sameDayDelivery_обещает_привезти_сегодня() {
        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new SameDayDelivery())
                .build(new OrderId("ORD-1"));

        String output = captureStdout(() -> notifier.orderPlaced(order));

        assertThat(output.trim()).isEqualTo(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 1250.00 руб. Экспресс-доставка: привезём сегодня.");
    }

    @Test
    void expressDelivery_обещает_привезти_завтра() {
        Order order = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-2"));

        String output = captureStdout(() -> notifier.orderPlaced(order));

        assertThat(output.trim()).isEqualTo(
                "[EMAIL anna@example.ru] Анна, заказ ORD-2 принят. Сумма: 850.00 руб. Экспресс-доставка: привезём завтра.");
    }

    @Test
    void курьер_и_самовывоз_без_обещания_экспресса() {
        Order courier = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-3"));
        Order pickup = Order.builder()
                .customer(anna)
                .item("Кружка", 1, rubles(350))
                .delivery(new Pickup())
                .build(new OrderId("ORD-4"));

        assertThat(captureStdout(() -> notifier.orderPlaced(courier)).trim()).isEqualTo(
                "[EMAIL anna@example.ru] Анна, заказ ORD-3 принят. Сумма: 650.00 руб.");
        assertThat(captureStdout(() -> notifier.orderPlaced(pickup)).trim()).isEqualTo(
                "[EMAIL anna@example.ru] Анна, заказ ORD-4 принят. Сумма: 350.00 руб.");
    }

    private static String captureStdout(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8);
    }
}
