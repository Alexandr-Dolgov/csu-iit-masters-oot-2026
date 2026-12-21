package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.DeliveryTariff;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class ConsoleNotifierTest {

    @Test
    void конструктор_без_параметров_печатает_по_русски_как_раньше() {
        ConsoleNotifier notifier = new ConsoleNotifier();
        Order small = order("Анна", 3490, new Pickup());
        Order large = order("Анна", 20_000, new Pickup());

        assertThat(output(() -> notifier.orderPlaced(small)))
                .isEqualTo("[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.");
        assertThat(output(() -> notifier.orderPaid(small)))
                .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 оплачен");
        assertThat(output(() -> notifier.orderShipped(small)))
                .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 0 дн.");
        assertThat(output(() -> notifier.orderCancelled(small, rubles(0))))
                .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 отменён");
        assertThat(output(() -> notifier.orderPlaced(large)))
                .isEqualTo("[SMS +79000000001] Анна, заказ ORD-1 принят. Сумма: 20000.00 руб.");
    }

    @Test
    void русская_фабрика_добавляет_приписку_об_экспрессе() {
        ConsoleNotifier notifier = new ConsoleNotifier(new RuTemplates());
        Order express = order("Анна", 2990, new ExpressDelivery());

        assertThat(output(() -> notifier.orderPlaced(express)))
                .isEqualTo("[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб."
                        + " Экспресс-доставка: привезём завтра.");
    }

    @Test
    void английская_фабрика_печатает_английские_тексты_и_формат_RUB() {
        ConsoleNotifier notifier = new ConsoleNotifier(new EnTemplates());
        Order express = order("Anna", 2990, new ExpressDelivery());
        Order paid = order("Anna", 3490, new Pickup());
        Order cancelled = order("Anna", 3490, new Pickup());

        assertThat(output(() -> notifier.orderPlaced(express)))
                .isEqualTo("[EMAIL anna@example.ru] Anna, order ORD-1 placed. Total: RUB 3490.00"
                        + " Express delivery: tomorrow.");
        assertThat(output(() -> notifier.orderPaid(paid)))
                .isEqualTo("[EMAIL anna@example.ru] Order ORD-1 paid");
        assertThat(output(() -> notifier.orderShipped(express)))
                .isEqualTo("[EMAIL anna@example.ru] Order ORD-1 shipped, 1 day(s)");
        assertThat(output(() -> notifier.orderCancelled(cancelled, rubles(0))))
                .isEqualTo("[EMAIL anna@example.ru] Order ORD-1 cancelled");
    }

    @Test
    void английская_фабрика_сохраняет_правило_выбора_канала() {
        ConsoleNotifier notifier = new ConsoleNotifier(new EnTemplates());
        Order large = order("Anna", 20_000, new Pickup());

        assertThat(output(() -> notifier.orderPlaced(large)))
                .isEqualTo("[SMS +79000000001] Anna, order ORD-1 placed. Total: RUB 20000.00");
    }

    @Test
    void правило_канала_прежнее_для_всех_событий_и_порога() {
        ConsoleNotifier notifier = new ConsoleNotifier();
        Order large = order("Анна", 20_000, new Pickup());
        Order boundary = order("Анна", 10_000, new Pickup());

        assertThat(output(() -> notifier.orderPaid(large)))
                .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 оплачен");
        assertThat(output(() -> notifier.orderCancelled(large, rubles(1000))))
                .isEqualTo("[EMAIL anna@example.ru] Заказ ORD-1 отменён");
        assertThat(output(() -> notifier.orderShipped(large)))
                .isEqualTo("[SMS +79000000001] Заказ ORD-1 передан в доставку, срок 0 дн.");
        assertThat(output(() -> notifier.orderPlaced(boundary)))
                .isEqualTo("[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 10000.00 руб.");
    }

    private static Order order(String name, long price, DeliveryTariff delivery) {
        return Order.builder()
                .customer(new Customer(new CustomerId("c-1"), name,
                        new Email("anna@example.ru"), "+79000000001"))
                .item("Товар", 1, rubles(price))
                .delivery(delivery)
                .build(new OrderId("ORD-1"));
    }

    private static String output(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).strip();
    }
}
