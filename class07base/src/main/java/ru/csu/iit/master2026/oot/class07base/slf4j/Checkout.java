package ru.csu.iit.master2026.oot.class07base.slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Тот же Checkout на SLF4J. Код зависит только от slf4j-api: Logger — порт библиотеки,
 * slf4j-simple или Logback на classpath — адаптер порта. Сменить журнал — сменить зависимость в pom.
 */
public class Checkout {

    private static final Logger log = LoggerFactory.getLogger(Checkout.class);

    public void pay(String orderId, long rubles) {
        // {} — строка собирается, только если уровень INFO включён
        log.info("Оплата {} на {} руб.", orderId, rubles);
    }
}
