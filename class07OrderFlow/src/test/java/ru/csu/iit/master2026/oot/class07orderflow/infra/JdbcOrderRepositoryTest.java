package ru.csu.iit.master2026.oot.class07orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderStatus;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JdbcOrderRepositoryTest extends OrderRepositoryContract {

    @Override
    protected OrderRepository emptyRepository() {
        return new JdbcOrderRepository("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    @Test
    void клиент_тариф_промокод_страховка_восстановлены() {
        Order saved = laptop();
        orders.save(saved);

        Order found = orders.find(saved.id()).orElseThrow();

        assertThat(found.customer().phone()).isEqualTo("+79000000003");
        assertThat(found.delivery()).isEqualTo(saved.delivery());
        assertThat(found.promo()).isEqualTo(saved.promo());
        assertThat(found.insured()).isTrue();
    }

    @Test
    void отменённый_оплаченный_заказ_восстановлен_без_оплаты() {
        Order order = laptop();
        order.pay();
        order.cancel();
        orders.save(order);

        Order found = orders.find(order.id()).orElseThrow();

        assertThat(found.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(found.status().paid()).isFalse();
    }

    @Test
    void без_save_изменение_в_базу_не_попадает() {
        Order order = laptop();
        orders.save(order);

        order.pay();

        assertThat(orders.find(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.NEW);
    }
}
