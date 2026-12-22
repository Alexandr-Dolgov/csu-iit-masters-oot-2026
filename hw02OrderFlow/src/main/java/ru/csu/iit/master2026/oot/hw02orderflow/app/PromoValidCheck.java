package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDate;

/** Проверка: промокод не истёк. */
public class PromoValidCheck implements OrderCheck {

    private final Clock clock;

    public PromoValidCheck(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void check(Order order, OrderCheckChain chain) {
        if (!order.promo().validOn(LocalDate.now(clock))) {
            throw new IllegalArgumentException("Промокод " + order.promo() + " истёк");
        }
        chain.proceed(order);
    }
}