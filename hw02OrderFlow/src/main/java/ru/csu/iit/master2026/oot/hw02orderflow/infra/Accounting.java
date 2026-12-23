package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Бухгалтерия: подписана только на отмену заказа. Возврат печатает с датой по часам. */
public final class Accounting {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final Clock clock;

    public Accounting(Clock clock) {
        this.clock = clock;
    }

    @EventListener
    @Order(0)
    public void onOrderCancelled(OrderCancelled event) {
        Money refund = event.refund();
        if (refund.compareTo(Money.ZERO) > 0) {
            System.out.println("Возврат " + refund + " по заказу " + event.order().id()
                    + ", " + DATE.format(LocalDate.now(clock)));
        }
    }
}
