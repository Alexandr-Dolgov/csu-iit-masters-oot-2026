package ru.csu.iit.master2026.oot.hw01orderflow.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.csu.iit.master2026.oot.hw01orderflow.domain.Money.rubles;

class DeliveryTariffTest {

    @Test
    void курьер_платный_до_5000() {
        assertThat(new CourierDelivery().cost(rubles(4999))).isEqualTo(rubles(300));
    }

    @Test
    void курьер_бесплатный_от_5000() {
        assertThat(new CourierDelivery().cost(rubles(5000))).isEqualTo(Money.ZERO);
    }

    @Test
    void экспресс_500_на_следующий_день() {
        var express = new ExpressDelivery();

        assertThat(express.cost(rubles(64990))).isEqualTo(rubles(500));
        assertThat(express.days()).isEqualTo(1);
    }

    @Test
    void доставка_в_день_заказа_имеет_фиксированную_цену() {
        var delivery = new SameDayDelivery();

        assertThat(delivery.cost(rubles(1000))).isEqualTo(rubles(900));
        assertThat(delivery.cost(rubles(10000))).isEqualTo(rubles(900));
    }

    @Test
    void доставка_в_день_заказа_занимает_ноль_дней() {
        assertThat(new SameDayDelivery().days()).isZero();
    }

    @Test
    void только_экспресс_тарифы_считаются_экспрессом() {
        assertThat(new ExpressDelivery().isExpress()).isTrue();
        assertThat(new SameDayDelivery().isExpress()).isTrue();
        assertThat(new CourierDelivery().isExpress()).isFalse();
        assertThat(new Pickup().isExpress()).isFalse();
    }

    @Test
    void тарифы_возвращают_правильные_обещания_доставки() {
        assertThat(new ExpressDelivery().deliveryPromise()).isEqualTo("завтра");
        assertThat(new SameDayDelivery().deliveryPromise()).isEqualTo("сегодня");
        assertThat(new CourierDelivery().deliveryPromise()).isEmpty();
        assertThat(new Pickup().deliveryPromise()).isEmpty();
    }
}
