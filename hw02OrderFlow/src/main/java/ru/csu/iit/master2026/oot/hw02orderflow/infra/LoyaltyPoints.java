package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Customer;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LoyaltyPoints {

    private static final int VALIDITY_DAYS = 365;

    private final Clock clock;
    private final Map<CustomerId, List<Accrual>> accruals = new HashMap<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = clock;
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        CustomerId customerId = event.order().customer().id();
        Money points = event.order().total().percent(1);
        LocalDate date = LocalDate.now(clock);

        accruals.computeIfAbsent(customerId, ignored -> new ArrayList<>())
                .add(new Accrual(points, date));
    }

    public Money balance(CustomerId customer) {
        return balanceAt(customer, LocalDate.now(clock));
    }
    Money balanceAt(CustomerId customer, LocalDate today){
        LocalDate firstValidDate = today.minusDays(VALIDITY_DAYS -1);

        return accruals.getOrDefault(customer, List.of()).stream()
                .filter(accrual -> !accrual.date().isBefore(firstValidDate))
                .filter(accrual -> !accrual.date().isAfter(today))
                .map(Accrual::amount)
                .reduce(Money.ZERO, Money::plus);
    }

    private record Accrual(Money amount, LocalDate date) {
    }
}