package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Баллы: 1% от суммы отправленного заказа, действуют 365 дней, считая день начисления. */
public final class LoyaltyPoints {

    private static final int PERCENT = 1;
    private static final int VALID_DAYS = 365;

    private record Accrual(LocalDate date, Money points) {

        boolean validOn(LocalDate day) {
            return day.isBefore(date.plusDays(VALID_DAYS));
        }
    }

    private final Clock clock;
    private final Map<CustomerId, List<Accrual>> accruals = new HashMap<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = clock;
    }

    /** Раньше уведомлений (у них порядок по умолчанию — последний): сбой SMS не лишит клиента баллов. */
    @EventListener
    @Order(1)
    public void on(OrderShipped event) {
        accruals.computeIfAbsent(event.order().customer().id(), id -> new ArrayList<>())
                .add(new Accrual(LocalDate.now(clock), event.order().total().percent(PERCENT)));
    }

    public Money balance(CustomerId customer) {
        LocalDate today = LocalDate.now(clock);
        return accruals.getOrDefault(customer, List.of()).stream()
                .filter(accrual -> accrual.validOn(today))
                .map(Accrual::points)
                .reduce(Money.ZERO, Money::plus);
    }
}
