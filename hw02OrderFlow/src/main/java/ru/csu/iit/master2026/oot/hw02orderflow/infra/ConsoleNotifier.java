package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.app.Notifier;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.ExpressDelivery;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.util.Objects;

/** Правила поддержки из legacy: тексты сообщений; крупные заказы — по SMS, остальные — письмом. */
public final class ConsoleNotifier implements Notifier {

    private static final Money SMS_FROM = Money.rubles(10_000);

    private final MessageTemplates templates;

    /** Прежнее поведение: русские тексты и русский формат денег. */
    public ConsoleNotifier() {
        this(new RuTemplates());
    }

    public ConsoleNotifier(MessageTemplates templates) {
        this.templates = Objects.requireNonNull(templates);
    }

    @Override
    public void orderPlaced(Order order) {
        Phrases phrases = templates.phrases();
        String amount = templates.moneyFormat().format(order.total());
        String text = phrases.orderPlaced(order.customer().name(), order.id(), amount);
        if (order.delivery() instanceof ExpressDelivery) {
            text += phrases.expressSuffix();
        }
        smsOrEmail(order, text);
    }

    @Override
    public void orderPaid(Order order) {
        email(order, templates.phrases().orderPaid(order.id()));
    }

    @Override
    public void orderShipped(Order order) {
        smsOrEmail(order, templates.phrases().orderShipped(order.id(), order.delivery().days()));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        email(order, templates.phrases().orderCancelled(order.id()));
    }

    private void smsOrEmail(Order order, String text) {
        if (order.total().compareTo(SMS_FROM) > 0) {
            System.out.println("[SMS " + order.customer().phone() + "] " + text);
        } else {
            email(order, text);
        }
    }

    private void email(Order order, String text) {
        System.out.println("[EMAIL " + order.customer().email() + "] " + text);
    }
}
