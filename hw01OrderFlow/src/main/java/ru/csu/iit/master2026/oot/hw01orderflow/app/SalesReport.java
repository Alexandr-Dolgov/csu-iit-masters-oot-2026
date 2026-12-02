
package ru.csu.iit.master2026.oot.hw01orderflow.app;

import ru.csu.iit.master2026.oot.hw01orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.Order;
import ru.csu.iit.master2026.oot.hw01orderflow.domain.OrderId;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Отчёт для бухгалтерии: строка на заказ и итоги.
 */
public abstract class SalesReport {

    public record Totals(
            int count,
            int express,
            Money revenue,
            Optional<OrderId> largest
    ) {
    }

    private final OrderRepository orders;

    protected SalesReport(OrderRepository orders) {
        this.orders = orders;
    }

    public final String render() {
        StringBuilder out = new StringBuilder();

        header(out);

        List<Order> all = orders.findAll();

        int express = 0;
        Money revenue = Money.ZERO;

        boolean first = true;

        for (Order order : all) {
            if (order.delivery().isExpress()) {
                express++;
            }

            if (order.status().paid()) {
                revenue = revenue.plus(order.total());
            }

            beforeRow(out, order, first);
            row(out, order);
            afterRow(out, order);

            first = false;
        }

        Optional<OrderId> largest = all.stream()
                .max(Comparator.comparing(Order::total))
                .map(Order::id);

        footer(out, new Totals(all.size(), express, revenue, largest));

        return out.toString();
    }

    protected void header(StringBuilder out) {
    }

    /**
     * Крючок для разделителей между строками.
     * first = true означает первую строку.
     */
    protected void beforeRow(
            StringBuilder out,
            Order order,
            boolean first
    ) {
    }

    protected void afterRow(StringBuilder out, Order order) {
    }

    protected abstract void row(StringBuilder out, Order order);

    protected abstract void footer(StringBuilder out, Totals totals);
}
