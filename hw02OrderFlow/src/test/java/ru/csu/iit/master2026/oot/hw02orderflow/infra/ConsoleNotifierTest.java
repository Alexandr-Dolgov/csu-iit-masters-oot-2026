package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Pickup;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ResourceLock(Resources.SYSTEM_OUT)
class ConsoleNotifierTest {

    @Test
    void routesByCustomerThenStrictThresholdAndKeepsPaidAndCancelledOnEmail() {
        var notifier = new ConsoleNotifier(List.of(new SmsForCustomers(Set.of(new CustomerId("c-2"))),
                new SmsForLargeOrders(Money.rubles(10_000)), new EmailRule()));
        Order small = order("c-1", 3490);
        Order optedIn = order("c-2", 3490);
        Order boundary = order("c-1", 10_000);
        Order large = order("c-1", 10_001);

        List<String> lines = output(() -> {
            notifier.orderPlaced(small);
            notifier.orderShipped(optedIn);
            notifier.orderPlaced(boundary);
            notifier.orderShipped(large);
            notifier.orderPaid(optedIn);
            notifier.orderCancelled(large, Money.ZERO);
        });

        assertThat(lines).containsExactly(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                "[SMS +79000000001] Заказ ORD-1 передан в доставку, срок 0 дн.",
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 10000.00 руб.",
                "[SMS +79000000001] Заказ ORD-1 передан в доставку, срок 0 дн.",
                "[EMAIL anna@example.ru] Заказ ORD-1 оплачен",
                "[EMAIL anna@example.ru] Заказ ORD-1 отменён");
    }

    @Test
    void stopsAtFirstDeliveringRuleAndRejectsAnUnroutableMessage() {
        List<String> calls = new ArrayList<>();
        var notifier = new ConsoleNotifier(List.of(
                (order, text) -> calls.add("first"),
                (order, text) -> calls.add("second")));
        Order order = order("c-1", 3490);

        notifier.orderPlaced(order);

        assertThat(calls).containsExactly("first");
        assertThatThrownBy(() -> new ConsoleNotifier(List.of((o, text) -> false)).orderShipped(order))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void defaultRulesStillUseEmailForSmallOrdersAndSmsForLargeOrders() {
        var notifier = new ConsoleNotifier();

        assertThat(output(() -> {
            notifier.orderPlaced(order("c-2", 3490));
            notifier.orderPlaced(order("c-1", 10_001));
        })).containsExactly(
                "[EMAIL anna@example.ru] Анна, заказ ORD-1 принят. Сумма: 3490.00 руб.",
                "[SMS +79000000001] Анна, заказ ORD-1 принят. Сумма: 10001.00 руб.");
    }

    private static List<String> output(Runnable action) {
        var buffer = new ByteArrayOutputStream();
        PrintStream original = System.out;
        try (var capture = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
        } finally {
            System.setOut(original);
        }
        return buffer.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static Order order(String customer, int total) {
        return Order.builder()
                .customer(new Customer(new CustomerId(customer), "Анна", new Email("anna@example.ru"), "+79000000001"))
                .item("Чайник", 1, Money.rubles(total))
                .delivery(new Pickup())
                .build(new OrderId("ORD-1"));
    }
}
