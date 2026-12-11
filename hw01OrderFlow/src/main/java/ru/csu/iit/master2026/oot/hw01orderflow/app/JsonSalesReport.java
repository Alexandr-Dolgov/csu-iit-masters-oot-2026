package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class JsonSalesReport extends SalesReport {

    private String rowPrefix = "    ";

    public JsonSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("""
                {
                  "orders": [
                """);
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append(rowPrefix);
        rowPrefix = ",\n    ";
        out.append("{\"id\": \"")
                .append(order.id())
                .append("\", \"status\": \"")
                .append(order.status())
                .append("\", \"totalKopecks\": ")
                .append(order.total().kopecks())
                .append("}");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        if (totals.count() > 0) {
            out.append("\n");
        }

        String largestOrNullStr = totals.largest().isPresent()
                ? "\"" + totals.largest().get() + "\""
                : null;
        out.append("  ],\n")
                .append("  \"count\": ")
                .append(totals.count())
                .append(",\n  \"express\": ")
                .append(totals.express())
                .append(",\n  \"revenueKopecks\": ")
                .append(totals.revenue().kopecks())
                .append(",\n  \"largest\": ")
                .append(largestOrNullStr)
                .append("\n}\n");
    }
}
