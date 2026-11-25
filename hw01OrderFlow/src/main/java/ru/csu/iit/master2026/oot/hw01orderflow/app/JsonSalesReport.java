package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;


public class JsonSalesReport extends SalesReport {

    public JsonSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("{\n  \"orders\": [\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        // Если это не первый элемент (строка не заканчивается на '['), ставим запятую и перевод строки
        if (!out.toString().endsWith("[\n")) {
            out.append(",\n");
        }

        out.append("    {\"id\": \"").append(order.id())
                .append("\", \"status\": \"").append(order.status())
                .append("\", \"totalKopecks\": ").append(order.total().kopecks()) // ВНИМАНИЕ: тут может быть другой метод!
                .append("}");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("\n  ],\n");
        out.append("  \"count\": ").append(totals.count()).append(",\n");
        out.append("  \"express\": ").append(totals.express()).append(",\n");
        out.append("  \"revenueKopecks\": ").append(totals.revenue().kopecks()).append(",\n"); // И тут тоже!

        out.append("  \"largest\": ");
        if (totals.largest().isPresent()) {
            out.append("\"").append(totals.largest().get()).append("\"");
        } else {
            out.append("null");
        }
        out.append("\n}\n");
    }
}