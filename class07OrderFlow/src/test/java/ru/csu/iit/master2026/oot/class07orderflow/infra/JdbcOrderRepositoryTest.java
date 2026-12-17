package ru.csu.iit.master2026.oot.class07orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Email;
import ru.csu.iit.master2026.oot.class07orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Promo;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.class07orderflow.domain.Money.rubles;

class JdbcOrderRepositoryTest {

    private final JdbcOrderRepository orders =
            new JdbcOrderRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");

    private final Customer vera = new Customer(new CustomerId("c-3"), "Вера",
            new Email("vera@example.ru"), "+79000000003");

    private Order laptop() {
        return Order.builder()
                .customer(vera)
                .item("Ноутбук", 1, rubles(64990))
                .item("Сумка", 2, rubles(1500))
                .delivery(new ExpressDelivery())
                .promo(Promo.SAVE10)
                .insured()
                .build(orders.nextId());
    }

    @Test
    void идентификаторы_из_последовательности() {
        assertThat(orders.nextId()).isEqualTo(new OrderId("ORD-1"));
        assertThat(orders.nextId()).isEqualTo(new OrderId("ORD-2"));
    }

    @Test
    void из_базы_тот_же_заказ_та_же_сумма() {
        Order saved = laptop();
        orders.save(saved);

        Order loaded = orders.find(saved.id()).orElseThrow();

        assertThat(loaded).isEqualTo(saved);
        assertThat(loaded.total()).isEqualTo(saved.total());
        assertThat(loaded).containsExactlyElementsOf(saved);
        assertThat(loaded.customer().phone()).isEqualTo("+79000000003");
    }

    @Test
    void статус_восстанавливается_переходами() {
        Order order = laptop();
        orders.save(order);
        order.pay();
        order.ship();
        orders.save(order);

        Order loaded = orders.find(order.id()).orElseThrow();

        assertThat(loaded.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(loaded.status().paid()).isTrue();
    }
}
