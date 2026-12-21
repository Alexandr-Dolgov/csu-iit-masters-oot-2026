package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

/** Английское семейство текстов и формат денег. */
public final class EnTemplates implements MessageTemplates {

    private static final MoneyFormat MONEY = money ->
            "RUB %d.%02d".formatted(money.kopecks() / 100, money.kopecks() % 100);
    private static final Phrases PHRASES = new EnPhrases();

    @Override
    public Phrases phrases() {
        return PHRASES;
    }

    @Override
    public MoneyFormat moneyFormat() {
        return MONEY;
    }

    private static final class EnPhrases implements Phrases {

        @Override
        public String orderPlaced(String customerName, OrderId id, String amount) {
            return customerName + ", order " + id + " placed. Total: " + amount;
        }

        @Override
        public String expressSuffix() {
            return " Express delivery: tomorrow.";
        }

        @Override
        public String orderPaid(OrderId id) {
            return "Order " + id + " paid";
        }

        @Override
        public String orderShipped(OrderId id, int days) {
            return "Order " + id + " shipped, " + days + " day(s)";
        }

        @Override
        public String orderCancelled(OrderId id) {
            return "Order " + id + " cancelled";
        }
    }
}
