package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

@ResourceLock(Resources.SYSTEM_OUT)
class MessageTemplatesTest {

    private final Customer customer = new Customer(new CustomerId("c-1"), "Anna",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void englishMessagesUseRublesAndKeepChannelRules() {
        var order = Order.builder().customer(customer).item("Ноутбук", 1, new Money(1_000_005))
                .delivery(new ExpressDelivery()).build(new OrderId("ORD-1"));
        assertThat(messages(new ConsoleNotifier(new EnTemplates()), order)).containsExactly(
                "[SMS +79000000001] Anna, order ORD-1 placed. Total: RUB 10500.05 Express delivery: tomorrow.",
                "[EMAIL anna@example.ru] Order ORD-1 paid",
                "[SMS +79000000001] Order ORD-1 shipped, 1 day(s)",
                "[EMAIL anna@example.ru] Order ORD-1 cancelled");
    }

    @Test
    void defaultIsRussianAndThresholdStillUsesEmail() {
        var order = Order.builder().customer(customer).item("Заказ", 1, Money.rubles(10000))
                .delivery(new Pickup()).build(new OrderId("ORD-1"));
        var actual = messages(new ConsoleNotifier(), order);
        assertThat(actual).isEqualTo(messages(new ConsoleNotifier(new RuTemplates()), order));
        assertThat(actual).containsExactly(
                "[EMAIL anna@example.ru] Anna, заказ ORD-1 принят. Сумма: 10000.00 руб.",
                "[EMAIL anna@example.ru] Заказ ORD-1 оплачен",
                "[EMAIL anna@example.ru] Заказ ORD-1 передан в доставку, срок 0 дн.",
                "[EMAIL anna@example.ru] Заказ ORD-1 отменён");
    }

    private List<String> messages(ConsoleNotifier notifier, Order order) {
        var original = System.out;
        var bytes = new ByteArrayOutputStream();
        try (var stream = new PrintStream(bytes, true, UTF_8)) {
            System.setOut(stream);
            notifier.orderPlaced(order);
            notifier.orderPaid(order);
            notifier.orderShipped(order);
            notifier.orderCancelled(order, order.total());
        } finally {
            System.setOut(original);
        }
        return bytes.toString(UTF_8).lines().toList();
    }
}
