package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.List;

/** Правила поддержки из legacy: тексты сообщений; крупные заказы — по SMS, остальные — письмом. */
public final class ConsoleNotifier implements Notifier {

    private static final Money SMS_FROM = Money.rubles(10_000);
    private final List<ChannelRule> rules;

    public ConsoleNotifier() {
        this.rules = List.of(
                new SmsForLargeOrders(SMS_FROM),
                new EmailRule()
        );
    }

    public ConsoleNotifier(List<ChannelRule> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("Rules list cannot be null or empty");
        }
        this.rules = List.copyOf(rules);
    }

    @Override
    public void orderPlaced(Order order) {
        String text = order.customer().name() + ", заказ " + order.id()
                + " принят. Сумма: " + order.total();
        if (order.delivery() instanceof ExpressDelivery) {
            text += " Экспресс-доставка: привезём завтра.";
        }
        deliverByRules(order, text);
    }

    @Override
    public void orderPaid(Order order) {
        email(order, "Заказ " + order.id() + " оплачен");
    }

    @Override
    public void orderShipped(Order order) {
        String text = "Заказ " + order.id() + " передан в доставку, срок "
                + order.delivery().days() + " дн.";
        deliverByRules(order, text);
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        email(order, "Заказ " + order.id() + " отменён");
    }

    private void deliverByRules(Order order, String text) {
        for (ChannelRule rule : rules) {
            if (rule.deliver(order, text)) {
                return;
            }
        }
        throw new IllegalStateException("No channel rule handled the message for order " + order.id());
    }

    private void email(Order order, String text) {
        System.out.println("[EMAIL " + order.customer().email() + "] " + text);
    }
}
