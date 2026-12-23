package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/** Прокси записывает результат каждого обращения к хранилищу. */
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
        return audit("nextId", inner::nextId, OrderId::toString);
    }

    @Override
    public void save(Order order) {
        audit("save " + order.id(), () -> {
            inner.save(order);
            return order;
        }, saved -> saved.status().name());
    }

    @Override
    public Optional<Order> find(OrderId id) {
        return audit("find " + id, () -> inner.find(id),
                result -> result.isPresent() ? "found" : "missing");
    }

    @Override
    public List<Order> findAll() {
        return audit("findAll", inner::findAll, orders -> Integer.toString(orders.size()));
    }

    private <T> T audit(String operation, Supplier<T> action, Function<T, String> describe) {
        T result;
        try {
            result = action.get();
        } catch (RuntimeException e) {
            record(operation, "failed");
            throw e;
        }
        record(operation, describe.apply(result));
        return result;
    }

    private void record(String operation, String result) {
        log.record(LocalDateTime.now(clock).format(TIME) + " " + operation + " " + result);
    }
}
