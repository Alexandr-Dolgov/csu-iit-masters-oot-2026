
package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class JsonSalesReport extends SalesReport {

    public JsonSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("{\n");
        out.append("  \"orders\": [\n");
    }

    @Override
    protected void beforeRow(
            StringBuilder out,
            Order order,
            boolean first
    ) {
        if (!first) {
            out.append(",\n");
        }
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("    {\"id\": \"")
                .append(escapeJson(order.id().toString()))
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

        out.append("  ],\n");
        out.append("  \"count\": ")
                .append(totals.count()).append(",\n");
        out.append("  \"express\": ")
                .append(totals.express()).append(",\n");
        out.append("  \"revenueKopecks\": ")
                .append(totals.revenue().kopecks()).append(",\n");
        out.append("  \"largest\": ");

        if (totals.largest().isPresent()) {
            out.append("\"")
                    .append(escapeJson(
                            totals.largest().get().toString()
                    ))
                    .append("\"");
        } else {
            out.append("null");
        }

        out.append("\n}\n");
    }

    private static String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
