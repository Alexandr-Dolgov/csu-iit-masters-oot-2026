package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class LoyaltyPoints {

    private record Entry(LocalDate awardedOn, Money points) {}

    private static final long EXPIRATION_DAYS = 365;
    private static final int LOYALTY_PERCENT = 1;

    private final Clock clock;
    private final Map<CustomerId, List<Entry>> entries = new HashMap<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        Order order = event.order();
        Money points = order.total().percent(LOYALTY_PERCENT);
        LocalDate awardedOn = LocalDate.now(clock);
        entries.computeIfAbsent(order.customer().id(), ignored -> new ArrayList<>())
                .add(new Entry(awardedOn, points));
    }

    public Money balance(CustomerId customerId) {
        List<Entry> customerEntries = entries.get(customerId);
        if (customerEntries == null || customerEntries.isEmpty()) {
            return Money.ZERO;
        }
        LocalDate today = LocalDate.now(clock);
        Money total = Money.ZERO;
        for (Entry entry : customerEntries) {
            long ageDays = ChronoUnit.DAYS.between(entry.awardedOn(), today);
            if (ageDays < EXPIRATION_DAYS) {
                total = total.plus(entry.points());
            }
        }

        return total;
    }
}
