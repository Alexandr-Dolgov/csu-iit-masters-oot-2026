package ru.csu.iit.master2026.oot.class07orderflow.infra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CourierDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.class07orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Email;
import ru.csu.iit.master2026.oot.class07orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderId;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderStatus;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Promo;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.class07orderflow.domain.Money.rubles;

/**
 * Контракт порта {@link OrderRepository}: одни и те же проверки для каждого адаптера порта.
 * Адаптер проходит контракт — сценарии могут работать с ним вместо любого другого (LSP, занятие 2).
 */
abstract class OrderRepositoryContract {

    protected OrderRepository orders;

    protected final Customer vera = new Customer(new CustomerId("c-3"), "Вера",
            new Email("vera@example.ru"), "+79000000003");

    /** Каждый тест получает пустое хранилище. */
    protected abstract OrderRepository emptyRepository();

    @BeforeEach
    void setUp() {
        orders = emptyRepository();
    }

    protected Order laptop() {
        return Order.builder()
                .customer(vera)
                .item("Ноутбук", 1, rubles(64990))
                .item("Сумка", 2, rubles(1500))
                .delivery(new ExpressDelivery())
                .promo(Promo.SAVE10)
                .insured()
                .build(orders.nextId());
    }

    protected Order kettle() {
        return Order.builder()
                .customer(vera)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(orders.nextId());
    }

    @Test
    void идентификаторы_по_порядку_с_первого() {
        assertThat(orders.nextId()).isEqualTo(new OrderId("ORD-1"));
        assertThat(orders.nextId()).isEqualTo(new OrderId("ORD-2"));
    }

    @Test
    void сохранённый_заказ_находится_с_той_же_суммой() {
        Order saved = laptop();
        orders.save(saved);

        Order found = orders.find(saved.id()).orElseThrow();

        assertThat(found).isEqualTo(saved);
        assertThat(found.total()).isEqualTo(saved.total());
        assertThat(found).containsExactlyElementsOf(saved);
    }

    @Test
    void новый_статус_виден_после_save() {
        Order order = laptop();
        orders.save(order);
        order.pay();
        order.ship();
        orders.save(order);

        assertThat(orders.find(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.SHIPPED);
    }

    @Test
    void неизвестный_заказ_не_найден() {
        assertThat(orders.find(new OrderId("ORD-404"))).isEmpty();
    }

    @Test
    void все_заказы_в_порядке_сохранения() {
        Order first = laptop();
        Order second = kettle();
        orders.save(second);
        orders.save(first);
        orders.save(second);

        assertThat(orders.findAll()).containsExactly(second, first);
    }
}
