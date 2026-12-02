package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class HtmlSalesReport extends SalesReport{
    public HtmlSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("<table>\n");
        out.append("<tr><th>id</th><th>status</th><th>total</th></tr>\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("<tr><td>%s</td><td>%s</td><td>%s</td></tr>\n"
                .formatted(order.id(),order.status(),order.total()));
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("<tr><td colspan=\"2\">Заказов: %d, экспресс: %d, крупнейший: %s</td><td>%s</td></tr>\n"
                .formatted(totals.count(),totals.express(),totals.largest().map(Object::toString).orElse("—"),totals.revenue()));
        out.append("</table>\n");
    }
}
