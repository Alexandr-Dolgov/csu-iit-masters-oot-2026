package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Русское семейство текстов и формат денег. */
public final class RuTemplates implements MessageTemplates {

    private static final MoneyFormat MONEY = Money::toString;
    private static final Phrases PHRASES = new RuPhrases();

    @Override
    public Phrases phrases() {
        return PHRASES;
    }

    @Override
    public MoneyFormat moneyFormat() {
        return MONEY;
    }

    private static final class RuPhrases implements Phrases {

        @Override
        public String orderPlaced(String customerName, OrderId id, String amount) {
            return customerName + ", заказ " + id + " принят. Сумма: " + amount;
        }

        @Override
        public String expressSuffix() {
            return " Экспресс-доставка: привезём завтра.";
        }

        @Override
        public String orderPaid(OrderId id) {
            return "Заказ " + id + " оплачен";
        }

        @Override
        public String orderShipped(OrderId id, int days) {
            return "Заказ " + id + " передан в доставку, срок " + days + " дн.";
        }

        @Override
        public String orderCancelled(OrderId id) {
            return "Заказ " + id + " отменён";
        }
    }
}
