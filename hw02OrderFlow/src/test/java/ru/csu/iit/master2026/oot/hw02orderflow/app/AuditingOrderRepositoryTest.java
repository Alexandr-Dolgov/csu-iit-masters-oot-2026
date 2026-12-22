package ru.csu.iit.master2026.oot.hw02orderflow.app;

import org.junit.jupiter.api.Test;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.*;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryAuditLog;
import ru.csu.iit.master2026.oot.hw02orderflow.infra.InMemoryOrderRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw02orderflow.domain.Money.rubles;

class AuditingOrderRepositoryTest {

    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-10T10:00:00+05:00"), ZoneId.of("Asia/Yekaterinburg"));

    private static Order order() {
        Customer anna = new Customer(new CustomerId("c-1"), "Анна",
                new Email("anna@example.ru"), "+79000000001");
        return Order.builder()
                .customer(anna)
                .item("Чайник", 1, rubles(2490))
                .delivery(new CourierDelivery())
                .build(new OrderId("ORD-1"));
    }

    @Test
    void logsNextId() {
        InMemoryAuditLog log = new InMemoryAuditLog();
        OrderRepository repo = new AuditingOrderRepository(new InMemoryOrderRepository(), CLOCK, log);

        repo.nextId();

        assertThat(log.lines()).containsExactly("2026-12-10 10:00:00 nextId ORD-1");
    }

    @Test
    void logsSaveWithStatus() {
        InMemoryAuditLog log = new InMemoryAuditLog();
        OrderRepository repo = new AuditingOrderRepository(new InMemoryOrderRepository(), CLOCK, log);

        repo.save(order());

        assertThat(log.lines()).containsExactly("2026-12-10 10:00:00 save ORD-1 NEW");
    }

    @Test
    void logsFindFoundAndMissing() {
        InMemoryAuditLog log = new InMemoryAuditLog();
        OrderRepository inner = new InMemoryOrderRepository();
        OrderRepository repo = new AuditingOrderRepository(inner, CLOCK, log);
        Order order = order();
        repo.save(order);

        repo.find(order.id());
        repo.find(new OrderId("ORD-9"));

        assertThat(log.lines()).containsExactly(
                "2026-12-10 10:00:00 save ORD-1 NEW",
                "2026-12-10 10:00:00 find ORD-1 found",
                "2026-12-10 10:00:00 find ORD-9 missing");
    }

    @Test
    void logsFindAllCount() {
        InMemoryAuditLog log = new InMemoryAuditLog();
        OrderRepository inner = new InMemoryOrderRepository();
        OrderRepository repo = new AuditingOrderRepository(inner, CLOCK, log);
        repo.save(order());
        repo.save(order());

        repo.findAll();

        assertThat(log.lines()).last().isEqualTo("2026-12-10 10:00:00 findAll 1");
    }

    @Test
    void logsFailedOnException() {
        InMemoryAuditLog log = new InMemoryAuditLog();
        OrderRepository failing = new OrderRepository() {
            public OrderId nextId() { throw new IllegalStateException("boom"); }
            public void save(Order order) { throw new IllegalStateException("boom"); }
            public Optional<Order> find(OrderId id) { throw new IllegalStateException("boom"); }
            public List<Order> findAll() { throw new IllegalStateException("boom"); }
        };
        OrderRepository repo = new AuditingOrderRepository(failing, CLOCK, log);

        try { repo.nextId(); } catch (IllegalStateException ignored) {}

        assertThat(log.lines()).containsExactly("2026-12-10 10:00:00 nextId failed");
    }
}