package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

public final class EnTemplates implements MessageTemplates {

    @Override
    public Phrases phrases() {
        return new EnPhrases();
    }

    @Override
    public MoneyFormat moneyFormat() {
        return money -> "RUB %d.%02d".formatted(money.kopecks() / 100, money.kopecks() % 100);
    }

    private static final class EnPhrases implements Phrases {

        @Override
        public String placed(String name, OrderId id, String total) {
            return name + ", order " + id + " placed. Total: " + total;
        }

        @Override
        public String express() {
            return " Express delivery: tomorrow.";
        }

        @Override
        public String paid(OrderId id) {
            return "Order " + id + " paid";
        }

        @Override
        public String shipped(OrderId id, int days) {
            return "Order " + id + " shipped, " + days + " day(s)";
        }

        @Override
        public String cancelled(OrderId id) {
            return "Order " + id + " cancelled";
        }
    }
}
