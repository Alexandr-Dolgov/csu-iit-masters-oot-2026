package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;

public final class YamlSalesReport extends SalesReport {

    public YamlSalesReport(OrderRepository orders) {
        super(orders);
    }

    @Override
    protected void header(StringBuilder out) {
        out.append("orders:");
    }

    @Override
    protected void row(StringBuilder out, Order order) {
        out.append("\n  - id: ").append(order.id())
                .append("\n    status: ").append(order.status())
                .append("\n    totalKopecks: ").append(order.total().kopecks());
    }

    @Override
    protected void footer(StringBuilder out, Totals totals) {
        if (totals.count() == 0) {
            out.append(" []");
        }
        out.append("\ncount: ").append(totals.count())
                .append("\nexpress: ").append(totals.express())
                .append("\nrevenueKopecks: ").append(totals.revenue().kopecks())
                .append("\nlargest: ").append(totals.largest().map(Object::toString).orElse("null"))
                .append('\n');
    }
}
