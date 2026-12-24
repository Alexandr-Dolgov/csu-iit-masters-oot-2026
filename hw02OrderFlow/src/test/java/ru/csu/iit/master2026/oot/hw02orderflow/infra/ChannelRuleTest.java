package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ChannelRuleTest {

    @Test
    void testIndividualRulesBehavior() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна", new Email("anna@example.ru"), "+79000000001");
        Customer boris = new Customer(new CustomerId("c-2"), "Борис", new Email("boris@example.ru"), "+79000000002");

        Order orderBorisSmall = Order.builder().customer(boris).item("Кружка", 1, Money.rubles(3490)).delivery(new CourierDelivery()).build(new OrderId("ORD-1"));
        Order orderAnnaSmall = Order.builder().customer(anna).item("Кружка", 1, Money.rubles(3490)).delivery(new CourierDelivery()).build(new OrderId("ORD-2"));
        Order orderAnnaLarge = Order.builder().customer(anna).item("Ноутбук", 1, Money.rubles(65490)).delivery(new CourierDelivery()).build(new OrderId("ORD-3"));

        ChannelRule ruleCustomers = new SmsForCustomers(Set.of(new CustomerId("c-2")));
        ChannelRule ruleLargeOrders = new SmsForLargeOrders(Money.rubles(10000));
        ChannelRule ruleEmail = new EmailRule();

        // SmsForCustomers matches Boris, doesn't match Anna
        assertTrue(ruleCustomers.deliver(orderBorisSmall, "test"));
        assertFalse(ruleCustomers.deliver(orderAnnaSmall, "test"));

        // SmsForLargeOrders matches large order, doesn't match small order
        assertTrue(ruleLargeOrders.deliver(orderAnnaLarge, "test"));
        assertFalse(ruleLargeOrders.deliver(orderAnnaSmall, "test"));

        // EmailRule always matches
        assertTrue(ruleEmail.deliver(orderAnnaSmall, "test"));
    }
}
