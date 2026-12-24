package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ChannelRuleChainTest {

    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;

    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
    }

    private String getOutputLines() {
        return outContent.toString(StandardCharsets.UTF_8).trim();
    }

    @Test
    void testVariant22ChannelRuleChainExamples() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001");
        Customer boris = new Customer(new CustomerId("c-2"), "Борис", new Email("boris@example.ru"), "+79000000002");

        // Chain: SmsForCustomers({c-2}) -> SmsForLargeOrders(10 000 руб.) -> EmailRule
        ChannelRule rule1 = new SmsForCustomers(Set.of(new CustomerId("c-2")));
        ChannelRule rule2 = new SmsForLargeOrders(Money.rubles(10_000));
        ChannelRule rule3 = new EmailRule();

        ConsoleNotifier notifier = new ConsoleNotifier(List.of(rule1, rule2, rule3));

        // 1. Борис (c-2), заказ 3490 руб. — попадает под SmsForCustomers -> отправляется по SMS (ровно одно сообщение)
        Order orderBorisSmall = Order.builder()
                .customer(boris)
                .item("Кружка", 1, Money.rubles(3490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        notifier.orderPlaced(orderBorisSmall);
        String[] borisLines = getOutputLines().split("\\R");
        assertEquals(1, borisLines.length);
        assertEquals("[SMS +79000000002] Борис, заказ ORD-1 принят. Сумма: 3790.00 руб.", borisLines[0]);
        outContent.reset();

        // 2. Анна (c-1), заказ 3490 руб. — не клиент из списка, сумма <= 10000 -> падает до EmailRule -> отправляется по Email (ровно одно сообщение)
        Order orderAnnaSmall = Order.builder()
                .customer(anna)
                .item("Кружка", 1, Money.rubles(3490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-2"));

        notifier.orderPlaced(orderAnnaSmall);
        String[] annaSmallLines = getOutputLines().split("\\R");
        assertEquals(1, annaSmallLines.length);
        assertEquals("[EMAIL anna@example.ru] Анна, заказ ORD-2 принят. Сумма: 3790.00 руб.", annaSmallLines[0]);
        outContent.reset();

        // 3. Анна (c-1), заказ 65490 руб. — не клиент из списка, но сумма > 10000 -> попадает под SmsForLargeOrders -> отправляется по SMS (ровно одно сообщение)
        Order orderAnnaLarge = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, Money.rubles(65490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-3"));

        notifier.orderPlaced(orderAnnaLarge);
        String[] annaLargeLines = getOutputLines().split("\\R");
        assertEquals(1, annaLargeLines.length);
        assertEquals("[SMS +79000000001] Анна, заказ ORD-3 принят. Сумма: 65490.00 руб.", annaLargeLines[0]);
        outContent.reset();

        // 4. orderPaid всегда отправляет ровно одно email-сообщение даже при наличии цепочки правил
        notifier.orderPaid(orderAnnaLarge);
        String[] paidLines = getOutputLines().split("\\R");
        assertEquals(1, paidLines.length);
        assertEquals("[EMAIL anna@example.ru] Заказ ORD-3 оплачен", paidLines[0]);
        outContent.reset();

        // 5. orderCancelled всегда отправляет ровно одно email-сообщение даже при наличии цепочки правил
        notifier.orderCancelled(orderAnnaLarge, Money.rubles(65490));
        String[] cancelledLines = getOutputLines().split("\\R");
        assertEquals(1, cancelledLines.length);
        assertEquals("[EMAIL anna@example.ru] Заказ ORD-3 отменён", cancelledLines[0]);
        outContent.reset();
    }

    @Test
    void testEmptyRulesThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> new ConsoleNotifier(List.of()));
    }

    @Test
    void testNoRuleHandlesMessageThrowsIllegalStateException() {
        ChannelRule falseRule = (order, text) -> false;
        ConsoleNotifier notifier = new ConsoleNotifier(List.of(falseRule));

        Order order = Order.builder()
                .customer(new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001"))
                .item("Тест", 1, Money.rubles(100))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-99"));

        assertThrows(IllegalStateException.class, () -> notifier.orderPlaced(order));
        assertThrows(IllegalStateException.class, () -> notifier.orderShipped(order));
    }
}
