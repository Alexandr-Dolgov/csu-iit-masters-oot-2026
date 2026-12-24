package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderCancelled;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Бухгалтерия: подписана только на {@link OrderCancelled}.
 * При ненулевом возврате печатает строку с датой по часам {@link Clock}.
 */
public final class Accounting {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final Clock clock;

    public Accounting(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @EventListener
    @Order(1)
    public void onOrderCancelled(OrderCancelled event) {
        if (event.refund().compareTo(Money.ZERO) > 0) {
            String date = LocalDate.now(clock).format(DATE_FORMAT);
            System.out.println("Возврат " + event.refund() + " по заказу " + event.order().id() + ", " + date);
        }
    }
}
