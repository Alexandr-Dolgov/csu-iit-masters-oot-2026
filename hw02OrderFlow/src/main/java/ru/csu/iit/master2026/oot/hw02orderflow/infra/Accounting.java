package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Бухгалтерия: печатает возврат по отмене оплаченного заказа. */
public final class Accounting {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final Clock clock;

    public Accounting(Clock clock) {
        this.clock = clock;
    }

    @Order(1)
    @EventListener
    public void on(OrderCancelled event) {
        if (event.refund().compareTo(Money.ZERO) > 0) {
            System.out.println("Возврат " + event.refund()
                    + " по заказу " + event.order().id()
                    + ", " + LocalDate.now(clock).format(DATE));
        }
    }
}
