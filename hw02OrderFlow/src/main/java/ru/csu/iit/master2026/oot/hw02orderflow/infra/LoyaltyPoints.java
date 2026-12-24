package ru.csu.iit.master2026.oot.hw02orderflow.infra;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.csu.iit.master2026.oot.hw02orderflow.app.OrderShipped;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.CustomerId;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Подписчик на OrderShipped: начисляет 1% баллов за отправленный заказ. */
@Component
public final class LoyaltyPoints {

    private final Clock clock;

    /** Запись начисления: клиент, сумма, дата. */
    record Award(CustomerId customer, Money amount, LocalDate date) {}

    private final List<Award> awards = new ArrayList<>();

    public LoyaltyPoints(Clock clock) {
        this.clock = clock;
    }

    @EventListener
    public void onOrderShipped(OrderShipped event) {
        Money points = event.order().total().percent(1);
        LocalDate today = LocalDate.now(clock);
        awards.add(new Award(event.order().customer().id(), points, today));
    }

    /** Сумма начислений, которым меньше 365 дней. */
    public Money balance(CustomerId customer) {
        LocalDate today = LocalDate.now(clock);
        Money total = Money.ZERO;
        for (Award award : awards) {
            if (award.customer.equals(customer)) {
                // Начисление действует 365 дней: от date включительно до date+365 не включительно
                if (!today.isAfter(award.date.plusDays(365))) {
                    total = total.plus(award.amount);
                }
            }
        }
        return total;
    }

    void addAward(CustomerId customer, Money amount, LocalDate date) {
        awards.add(new Award(customer, amount, date));
    }
}
