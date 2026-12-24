package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ChannelRuleTest {

    @Test
    void testChannelRulesVariant22Example() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001");
        Customer boris = new Customer(new CustomerId("c-2"), "Борис", new Email("boris@example.ru"), "+79000000002");

        Order orderBorisSmall = Order.builder().customer(boris).item("Кружка", 1, Money.rubles(3490)).delivery(new CourierDelivery()).build(new OrderId("ORD-1"));
        Order orderAnnaSmall = Order.builder().customer(anna).item("Кружка", 1, Money.rubles(3490)).delivery(new CourierDelivery()).build(new OrderId("ORD-2"));
        Order orderAnnaLarge = Order.builder().customer(anna).item("Ноутбук", 1, Money.rubles(65490)).delivery(new CourierDelivery()).build(new OrderId("ORD-3"));

        ChannelRule rule1 = new SmsForCustomers(Set.of(new CustomerId("c-2")));
        ChannelRule rule2 = new SmsForLargeOrders(Money.rubles(10000));
        ChannelRule rule3 = new EmailRule();

        var rules = java.util.List.of(rule1, rule2, rule3);

        // Boris (c-2) with 3490 -> matches rule1 (SmsForCustomers)
        assertTrue(rule1.deliver(orderBorisSmall, "test"));

        // Anna with 3490 -> doesn't match rule1, doesn't match rule2 (>10000), matches rule3 (EmailRule)
        assertFalse(rule1.deliver(orderAnnaSmall, "test"));
        assertFalse(rule2.deliver(orderAnnaSmall, "test"));
        assertTrue(rule3.deliver(orderAnnaSmall, "test"));

        // Anna with 65490 -> doesn't match rule1, matches rule2 (SmsForLargeOrders)
        assertFalse(rule1.deliver(orderAnnaLarge, "test"));
        assertTrue(rule2.deliver(orderAnnaLarge, "test"));
    }
}
