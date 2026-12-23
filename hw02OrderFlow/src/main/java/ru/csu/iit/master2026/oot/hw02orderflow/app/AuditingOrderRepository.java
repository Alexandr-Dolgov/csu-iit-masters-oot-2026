package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

/**
 * Прокси с журналом: каждый вызов хранилища передаётся {@code inner},
 * а после него в журнал пишется строка. Сценарии о журнале не знают.
 */
public final class AuditingOrderRepository implements OrderRepository {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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
        try {
            OrderId id = inner.nextId();
            record("nextId " + id);
            return id;
        } catch (RuntimeException e) {
            record("nextId failed");
            throw e;
        }
    }

    @Override
    public void save(Order order) {
        try {
            inner.save(order);
            record("save " + order.id() + " " + order.status());
        } catch (RuntimeException e) {
            record("save " + order.id() + " failed");
            throw e;
        }
    }

    @Override
    public Optional<Order> find(OrderId id) {
        try {
            Optional<Order> found = inner.find(id);
            record("find " + id + (found.isPresent() ? " found" : " missing"));
            return found;
        } catch (RuntimeException e) {
            record("find " + id + " failed");
            throw e;
        }
    }

    @Override
    public List<Order> findAll() {
        try {
            List<Order> all = inner.findAll();
            record("findAll " + all.size());
            return all;
        } catch (RuntimeException e) {
            record("findAll failed");
            throw e;
        }
    }

    private void record(String line) {
        log.record(TIME.format(LocalDateTime.now(clock)) + " " + line);
    }
}
