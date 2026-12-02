package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;

public final class HtmlSalesReport extends SalesReport {

    public HtmlSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("<table>\n<tr><th>id</th><th>status</th><th>total</th></tr>\n");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("<tr><td>").append(escapeId(order.id()))
                .append("</td><td>").append(order.status())
                .append("</td><td>").append(order.total())
                .append("</td></tr>\n");
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        out.append("<tr><td colspan=\"2\">Заказов: ").append(totals.count())
                .append(", экспресс: ").append(totals.express())
                .append(", крупнейший: ").append(totals.largest().map(HtmlSalesReport::escapeId).orElse("—"))
                .append("</td><td>").append(totals.revenue())
                .append("</td></tr>\n</table>\n");
    }

    private static String escapeId(OrderId id) {
        return id.value().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
