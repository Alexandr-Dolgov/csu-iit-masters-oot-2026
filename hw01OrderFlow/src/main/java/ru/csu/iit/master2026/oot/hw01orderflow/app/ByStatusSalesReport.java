package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ByStatusSalesReport extends SalesReport {

    private record StatusTotals(int count, Money total) {}

    public ByStatusSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("%-6s %-9s %s\n".formatted(order.id(), order.status(), order.total()));
    }

    @Override
    protected void statusSummary(StringBuilder out, List<Order> all) {
        Map<OrderStatus, StatusTotals> map = new LinkedHashMap<>();
        for (Order order : all) {
            OrderStatus status = order.status();
            StatusTotals current = map.getOrDefault(status, new StatusTotals(0, Money.ZERO));
            map.put(status, new StatusTotals(current.count() + 1, current.total().plus(order.total())));
        }
        for (Map.Entry<OrderStatus, StatusTotals> entry : map.entrySet()) {
            out.append("%s: %d, %s\n".formatted(entry.getKey(), entry.getValue().count(), entry.getValue().total()));
        }
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("Заказов: ").append(totals.count())
                .append(", экспресс: ").append(totals.express())
                .append(", выручка: ").append(totals.revenue())
                .append(", крупнейший: ").append(totals.largest().map(Object::toString).orElse("—"));
    }
}