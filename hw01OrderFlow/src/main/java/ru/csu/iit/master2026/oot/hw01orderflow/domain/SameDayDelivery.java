package ru.csu.iit.master2026.oot.hw01orderflow.domain;

public class SameDayDelivery implements DeliveryTariff {

    @Override
    public Money cost(Money goods) {
        // 900 руб. при любой сумме
        // ВАЖНО: посмотри, как создается Money в других классах.
        // Если там new Money(900), то пиши так. Если рубли в копейках, то 90000.
        return new Money(900);
    }

    @Override
    public int days() {
        return 0; // 0 дней
    }

    @Override
    public String getPromiseText() {
        return " Экспресс-доставка: привезём сегодня.";
    }

    @Override
    public boolean isExpress() {
        return true;
    }
}