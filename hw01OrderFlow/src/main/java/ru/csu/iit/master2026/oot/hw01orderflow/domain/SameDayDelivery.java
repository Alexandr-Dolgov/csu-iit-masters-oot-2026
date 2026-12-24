package ru.csu.iit.master2026.oot.hw01orderflow.domain;

/** Экспресс в день заказа: 900 руб., 0 дней. */
public record SameDayDelivery() implements DeliveryTariff {
    private static final Money PRICE = Money.rubles(900);

    @Override
    public Money cost(Money goods) {
        return PRICE;
    }

    @Override
    public int days() {
        return 0;
    }

    @Override
    public String notificationPromise() {
        return "Экспресс-доставка: привезём сегодня.";
    }

    @Override
    public boolean isExpress() {
        return true;
    }
}