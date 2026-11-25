package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

/** Отчёт в XML. Разметку собираем сами: структура фиксированная, библиотека не нужна. */
public final class XmlSalesReport extends SalesReport {

    public XmlSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        out.append("<report>\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("  <order");
        attribute(out, "id", order.id());
        attribute(out, "status", order.status());
        attribute(out, "totalKopecks", order.total().kopecks());
        out.append("/>\n");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("  <totals");
        attribute(out, "count", totals.count());
        attribute(out, "express", totals.express());
        attribute(out, "revenueKopecks", totals.revenue().kopecks());
        totals.largest().ifPresent(id -> attribute(out, "largest", id));
        out.append("/>\n");
        out.append("</report>\n");
    }

    private static void attribute(StringBuilder out, String name, Object value) {
        out.append(' ').append(name).append("=\"").append(escape(value)).append('"');
    }

    /** Экранирование значения атрибута в двойных кавычках. {@code &} заменяется первым. */
    private static String escape(Object value) {
        return String.valueOf(value)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
