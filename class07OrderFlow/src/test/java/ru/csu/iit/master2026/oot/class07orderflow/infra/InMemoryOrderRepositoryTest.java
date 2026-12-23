package ru.csu.iit.master2026.oot.class07orderflow.infra;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.class07orderflow.app.OrderRepository;
import ru.csu.iit.master2026.oot.class07orderflow.domain.Order;
import ru.csu.iit.master2026.oot.class07orderflow.domain.OrderStatus;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryOrderRepositoryTest extends OrderRepositoryContract {

    @Override
    protected OrderRepository emptyRepository() {
        return new InMemoryOrderRepository();
    }

    /** Фейк хранит сам объект: сценарий, который забыл save, на фейке зелёный, на базе — нет. */
    @Test
    void фейк_снисходительнее_изменение_видно_и_без_save() {
        Order order = laptop();
        orders.save(order);

        order.pay();

        assertThat(orders.find(order.id()).orElseThrow().status()).isEqualTo(OrderStatus.PAID);
    }
}
