package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

public final class SmsForLargeOrders implements ChannelRule {

    private final Money threshold;

    public SmsForLargeOrders(Money threshold) {
        this.threshold = Objects.requireNonNull(threshold, "threshold не должен быть null");
    }

    @Override
    public boolean deliver(Order order, String text) {
        if (order.total().compareTo(threshold) > 0) {
            System.out.println("[SMS " + order.customer().phone() + "] " + text);
            return true;
        }
        return false;
    }
}
