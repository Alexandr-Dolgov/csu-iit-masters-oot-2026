package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.OrderId;

public final class RuTemplates implements MessageTemplates {

    @Override
    public Phrases phrases() {
        return new RuPhrases();
    }

    @Override
    public MoneyFormat moneyFormat() {
        return Object::toString;
    }

    private static final class RuPhrases implements Phrases {

        @Override
        public String placed(String name, OrderId id, String total) {
            return name + ", заказ " + id + " принят. Сумма: " + total;
        }

        @Override
        public String express() {
            return " Экспресс-доставка: привезём завтра.";
        }

        @Override
        public String paid(OrderId id) {
            return "Заказ " + id + " оплачен";
        }

        @Override
        public String shipped(OrderId id, int days) {
            return "Заказ " + id + " передан в доставку, срок " + days + " дн.";
        }

        @Override
        public String cancelled(OrderId id) {
            return "Заказ " + id + " отменён";
        }
    }
}
