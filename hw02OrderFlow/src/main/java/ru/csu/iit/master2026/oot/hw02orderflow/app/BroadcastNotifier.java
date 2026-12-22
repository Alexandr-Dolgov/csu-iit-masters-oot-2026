
package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class BroadcastNotifier implements Notifier {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final List<Notifier> members;
    private final Clock clock;
    private final List<String> failures = new ArrayList<>();

    public BroadcastNotifier(List<Notifier> members, Clock clock) {
        if (members == null || members.isEmpty()) {
            throw new IllegalArgumentException("Список участников не должен быть пустым");
        }
        this.members = List.copyOf(members);
        this.clock = clock;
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
        broadcast("orderCancelled", order,
                n -> n.orderCancelled(order, refund));
    }

    private void broadcast(
            String event,
            Order order,
            Consumer<Notifier> notification
    ) {
        RuntimeException firstFailure = null;

        for (int i = 0; i < members.size(); i++) {
            try {
                notification.accept(members.get(i));
            } catch (RuntimeException exception) {
                if (firstFailure == null) {
                    firstFailure = exception;
                }

                String time = FORMAT.format(clock.instant().atZone(clock.getZone()));
                failures.add(time + " " + event + " " + order.id()
                        + " #" + (i + 1) + ": " + exception.getMessage());
            }
        }

        if (firstFailure != null) {
            throw new NotificationFailedException(
                    "Не удалось доставить уведомление " + event,
                    firstFailure
            );
        }
    }

    public List<String> failures() {
        return List.copyOf(failures);
    }
}
