package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderStatus;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ByStatusSalesReport extends SalesReport {

    private static final class Group {
        int count;
        Money sum = Money.ZERO;
    }

    private final TextSalesReport text;
    private final Map<OrderStatus, Group> groups = new LinkedHashMap<>();

    public ByStatusSalesReport(OrderRepository orders) {
        super(orders);
        this.text = new TextSalesReport(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        groups.clear();
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        text.row(out, order);
        Group g = groups.computeIfAbsent(order.status(), s -> new Group());
        g.count++;
        g.sum = g.sum.plus(order.total());
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        groups.forEach((status, g) ->
                out.append(status).append(": ").append(g.count).append(", ").append(g.sum).append('\n'));
        text.footer(out, totals);
    }
}
