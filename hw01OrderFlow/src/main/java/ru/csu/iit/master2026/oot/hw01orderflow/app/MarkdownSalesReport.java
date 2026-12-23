package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class MarkdownSalesReport extends SalesReport {

    public MarkdownSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("| id | status | total |\n")
                .append("|---|---|---|\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("| ")
                .append(order.id())
                .append(" | ")
                .append(order.status())
                .append(" | ")
                .append(order.total())
                .append(" |\n");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("\nЗаказов: ")
                .append(totals.count())
                .append(", экспресс: ")
                .append(totals.express())
                .append(", выручка: ")
                .append(totals.revenue())
                .append(", крупнейший: ")
                .append(totals.largest().map(Object::toString).orElse("-"))
                .append("\n");
    }
}
