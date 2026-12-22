package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;


public final class BroadcastNotifier implements Notifier {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<Notifier> members;
    private final Clock clock;
    private final List<String> failures = new ArrayList<>();

    public BroadcastNotifier(List<Notifier> members, Clock clock) {
        if (members == null || members.isEmpty()) {
            throw new IllegalArgumentException("Список участников не может быть пустым");
        }
        this.members = List.copyOf(members);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void orderPlaced(Order order) {
        broadcast("orderPlaced", order, n -> n.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        broadcast("orderPaid", order, n -> n.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        broadcast("orderShipped", order, n -> n.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        broadcast("orderCancelled", order, n -> n.orderCancelled(order, refund));
    }

    /** Журнал сбоев с момента создания. */
    public List<String> failures() {
        return List.copyOf(failures);
    }

    private void broadcast(String event, Order order, Consumer<Notifier> action) {
        RuntimeException first = null;

        for (int i = 0; i < members.size(); i++) {
            try {
                action.accept(members.get(i));
            } catch (RuntimeException e) {
                if (first == null) {
                    first = e;
                }
                failures.add(LocalDateTime.now(clock).format(FORMAT)
                        + " " + event
                        + " " + order.id()
                        + " #" + (i + 1)
                        + ": " + e.getMessage());
            }
        }

        if (first != null) {
            throw new NotificationFailedException(
                    "Не все участники получили уведомление " + event + " по заказу " + order.id(), first);
        }
    }
}
