package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Email;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class LoyaltyPointsTest {

    private static final ZoneId CHELYABINSK = ZoneId.of("Asia/Yekaterinburg");

    private final Customer anna = new Customer(new CustomerId("c-1"), "Анна",
            new Email("anna@example.ru"), "+79000000001");

    @Test
    void начисление_1_процента_от_суммы_заказа() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), CHELYABINSK);
        LoyaltyPoints loyalty = new LoyaltyPoints(clock);

        Order order = Order.builder()
                .customer(anna)
                .item("Ноутбук", 1, rubles(64990))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));

        loyalty.onOrderShipped(new OrderShipped(order));

        // 65490 * 1% = 654.90 руб.
        assertThat(loyalty.balance(anna.id())).isEqualTo(rubles(649).plus(new Money(90)));
    }

    @Test
    void баланс_нулевой_для_клиента_без_начислений() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), CHELYABINSK);
        LoyaltyPoints loyalty = new LoyaltyPoints(clock);
        CustomerId unknown = new CustomerId("c-99");

        assertThat(loyalty.balance(unknown)).isEqualTo(Money.ZERO);
    }

    @Test
    void начисления_старше_365_дней_сгорают() {
        Clock clock = Clock.fixed(Instant.parse("2027-12-11T10:00:00+05:00"), CHELYABINSK);
        LoyaltyPoints loyalty = new LoyaltyPoints(clock);

        CustomerId customer = anna.id();
        Money amount = rubles(654);

        // Добавляем начисление год назад
        loyalty.addAward(customer, amount, java.time.LocalDate.of(2026, 12, 10));
        // Добавляем начисление вчера
        loyalty.addAward(customer, amount, java.time.LocalDate.of(2027, 12, 10));

        // Первое должно сгореть (прошло 366 дней), второе — нет (прошёл 1 день)
        assertThat(loyalty.balance(customer)).isEqualTo(amount);
    }
}