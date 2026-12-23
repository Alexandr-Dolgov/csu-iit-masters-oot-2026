package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class LoyaltyPoints {

    private record Accrual(LocalDate date, Money amount) {
    }

    private final Clock clock;
    private final Map<CustomerId, List<Accrual>> accruals = new HashMap<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = clock;
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        Order order = event.order();
        Accrual accrual = new Accrual(LocalDate.now(clock), order.total().percent(1));
        accruals.computeIfAbsent(order.customer().id(), id -> new ArrayList<>()).add(accrual);
    }

    public Money balance(CustomerId customer) {
        LocalDate today = LocalDate.now(clock);
        return accruals.getOrDefault(customer, List.of()).stream()
                .filter(accrual -> today.isBefore(accrual.date().plusDays(365)))
                .map(Accrual::amount)
                .reduce(Money.ZERO, Money::plus);
    }
}
