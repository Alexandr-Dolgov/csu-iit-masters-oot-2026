package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class MarkdownSalesReport extends SalesReport{

    public MarkdownSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("| id | status | total |\n");
        out.append("|---|---|---|\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("| %s | %s | %s |\n".formatted(order.id(), order.status(), order.total()));
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("\nЗаказов: ").append(totals.count())
                .append(", экспресс: ").append(totals.express())
                .append(", выручка: ").append(totals.revenue())
                .append(", крупнейший: ").append(totals.largest().map(Object::toString).orElse("—"));
        out.append("\n");
    }
}
