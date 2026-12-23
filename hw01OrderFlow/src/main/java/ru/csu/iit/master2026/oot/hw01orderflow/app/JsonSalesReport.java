package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class JsonSalesReport extends SalesReport {

    public JsonSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("{\n  \"orders\": [\n");
    }

    @Override
    protected void betweenRows(StringBuilder out) {
        out.append(",\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("    {\"id\": \"").append(escape(order.id().toString()))
                .append("\", \"status\": \"").append(escape(String.valueOf(order.status())))
                .append("\", \"totalKopecks\": ").append(order.total().kopecks())
                .append('}');
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        if (totals.count() > 0) {
            out.append('\n');
        }
        String largest = totals.largest()
                .map(id -> "\"" + escape(id.toString()) + "\"")
                .orElse("null");
        out.append("  ],\n")
                .append("  \"count\": ").append(totals.count()).append(",\n")
                .append("  \"express\": ").append(totals.express()).append(",\n")
                .append("  \"revenueKopecks\": ").append(totals.revenue().kopecks()).append(",\n")
                .append("  \"largest\": ").append(largest).append("\n")
                .append("}\n");
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
