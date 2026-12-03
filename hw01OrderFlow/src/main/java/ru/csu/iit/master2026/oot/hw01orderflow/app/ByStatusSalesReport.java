package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;

import java.util.LinkedHashMap;
import java.util.Map;

/** Отчёт с итогами по статусам заказов. */
public final class ByStatusSalesReport extends SalesReport {

    private final Map<OrderStatus, Integer> counts = new LinkedHashMap<>();
    private final Map<OrderStatus, Money> sums = new LinkedHashMap<>();

    public ByStatusSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        counts.clear();
        sums.clear();
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("%-6s %-9s %s\n".formatted(
                order.id(), order.status(), order.total()));

        OrderStatus status = order.status();

        counts.put(status, counts.getOrDefault(status, 0) + 1);
        sums.put(status, sums.getOrDefault(status, Money.ZERO)
                .plus(order.total()));
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        for (OrderStatus status : counts.keySet()) {
            out.append(status).append(": ")
                    .append(counts.get(status)).append(", ")
                    .append(sums.get(status)).append("\n");
        }

        out.append("Заказов: ").append(totals.count())
                .append(", экспресс: ").append(totals.express())
                .append(", выручка: ").append(totals.revenue())
                .append(", крупнейший: ")
                .append(totals.largest().map(Object::toString).orElse("—"));
    }
}
