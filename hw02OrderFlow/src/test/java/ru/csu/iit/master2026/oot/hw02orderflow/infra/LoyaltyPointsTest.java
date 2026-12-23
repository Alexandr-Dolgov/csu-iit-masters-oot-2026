package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.MovableClock;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import static org.assertj.core.api.Assertions.assertThat;

class LoyaltyPointsTest {

    private static final CustomerId ANNA = new CustomerId("c-1");
    private static final CustomerId BORIS = new CustomerId("c-2");

    private final MovableClock clock = new MovableClock("2026-12-10T10:00:00");
    private final LoyaltyPoints points = new LoyaltyPoints(clock);

    @Test
    void один_процент_от_суммы_заказа() {
        points.on(new OrderShipped(laptop(ANNA)));

        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));
        assertThat(points.balance(ANNA)).hasToString("654.90 руб.");
    }

    @Test
    void без_начислений_ноль_чужие_баллы_не_видны() {
        points.on(new OrderShipped(laptop(ANNA)));

        assertThat(points.balance(BORIS)).isEqualTo(Money.ZERO);
    }

    @Test
    void последний_день_364_й_на_365_й_сгорают() {
        points.on(new OrderShipped(laptop(ANNA)));

        clock.moveTo("2027-12-09T23:59:59");
        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));

        clock.moveTo("2027-12-10T00:00:00");
        assertThat(points.balance(ANNA)).isEqualTo(Money.ZERO);
    }

    @Test
    void каждое_начисление_сгорает_в_свой_срок() {
        points.on(new OrderShipped(laptop(ANNA)));
        clock.moveTo("2027-06-01T10:00:00");
        points.on(new OrderShipped(laptop(ANNA)));
        assertThat(points.balance(ANNA)).isEqualTo(new Money(130_980));

        clock.moveTo("2027-12-10T00:00:00");

        assertThat(points.balance(ANNA)).isEqualTo(new Money(65_490));
    }

    private static Order laptop(CustomerId customer) {
        return Order.builder()
                .customer(new Customer(customer, "Клиент", new Email("client@example.ru"), "+79000000001"))
                .item("Ноутбук", 1, Money.rubles(64_990))
                .delivery(new ExpressDelivery())
                .build(new OrderId("ORD-1"));
    }
}
