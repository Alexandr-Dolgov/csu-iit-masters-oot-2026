package ru.csu.iit.master2026.oot.class07base.facade;

/** Код приложения: пишет в журнал через фасад и не знает, кто его прочитает. */
public class Checkout {

    private static final Log log = Logs.get(Checkout.class);

    public void pay(String orderId, long rubles) {
        log.info("Оплата " + orderId + " на " + rubles + " руб.");
    }
}
