package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Бонусные баллы: за отправленный заказ начисляется 1% с датой начисления. */
public final class LoyaltyPoints {

    private static final int VALID_DAYS = 365;

    private final Clock clock;
    private final List<Accrual> accruals = new ArrayList<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        Order order = event.order();
        accruals.add(new Accrual(
                order.customer().id(),
                order.total().percent(1),
                LocalDate.now(clock)));
    }

    /** Сумма начислений клиенту, которым меньше 365 дней. */
    public Money balance(CustomerId customer) {
        LocalDate today = LocalDate.now(clock);
        return accruals.stream()
                .filter(accrual -> accrual.customer().equals(customer))
                .filter(accrual -> !today.isBefore(accrual.date()))
                .filter(accrual -> today.isBefore(accrual.date().plusDays(VALID_DAYS)))
                .map(Accrual::amount)
                .reduce(Money.ZERO, Money::plus);
    }

    private record Accrual(CustomerId customer, Money amount, LocalDate date) {
    }
}
