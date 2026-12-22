package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/** Прокси с журналом: каждый вызов делегирует inner и пишет строку в AuditLog. */
public class AuditingOrderRepository implements OrderRepository {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderRepository inner;
    private final Clock clock;
    private final AuditLog log;

    public AuditingOrderRepository(OrderRepository inner, Clock clock, AuditLog log) {
        this.inner = inner;
        this.clock = clock;
        this.log = log;
    }

    @Override
    public OrderId nextId() {
        String prefix = now() + " nextId ";
        try {
            OrderId id = inner.nextId();
            log.record(prefix + id);
            return id;
        } catch (RuntimeException e) {
            log.record(prefix + "failed");
            throw e;
        }
    }

    @Override
    public void save(Order order) {
        try {
            inner.save(order);
            log.record(now() + " save " + order.id() + " " + order.status());
        } catch (RuntimeException e) {
            log.record(now() + " save " + order.id() + " failed");
            throw e;
        }
    }

    @Override
    public Optional<Order> find(OrderId id) {
        String prefix = now() + " find " + id + " ";
        try {
            Optional<Order> result = inner.find(id);
            log.record(prefix + (result.isPresent() ? "found" : "missing"));
            return result;
        } catch (RuntimeException e) {
            log.record(prefix + "failed");
            throw e;
        }
    }

    @Override
    public List<Order> findAll() {
        String prefix = now() + " findAll ";
        try {
            List<Order> result = inner.findAll();
            log.record(prefix + result.size());
            return result;
        } catch (RuntimeException e) {
            log.record(prefix + "failed");
            throw e;
        }
    }

    private String now() {
        return LocalDateTime.now(clock).format(FORMAT);
    }
}
