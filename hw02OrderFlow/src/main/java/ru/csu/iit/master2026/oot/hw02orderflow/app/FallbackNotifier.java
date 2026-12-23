package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

/**
 * Запасные каналы: уведомление пробуется по порядку до первого канала, который его доставил.
 * Канал, который трижды подряд не справился, отдыхает минуту — его не ждут на каждом уведомлении.
 *
 * <p>По строению — «Компоновщик»: много {@link Notifier} под видом одного. Но
 * {@link CompositeNotifier} доставляет всем, а этот — первому, кто смог.
 */
public final class FallbackNotifier implements Notifier {

    private static final int FAILURES_TO_SWITCH_OFF = 3;
    private static final Duration SWITCHED_OFF_FOR = Duration.ofMinutes(1);

    private final List<Channel> channels;
    private final Clock clock;

    public FallbackNotifier(List<Notifier> channels, Clock clock) {
        if (channels.isEmpty()) {
            throw new IllegalArgumentException("Нужен хотя бы один канал");
        }
        this.channels = channels.stream().map(Channel::new).toList();
        this.clock = clock;
    }

    @Override
    public void orderPlaced(Order order) {
        deliver(channel -> channel.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        deliver(channel -> channel.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        deliver(channel -> channel.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        deliver(channel -> channel.orderCancelled(order, refund));
    }

    private void deliver(Consumer<Notifier> notification) {
        NotificationFailedException last = null;
        for (Channel channel : channels) {
            if (channel.switchedOff(clock.instant())) {
                continue;
            }
            try {
                notification.accept(channel.notifier);
                channel.succeeded();
                return;
            } catch (NotificationFailedException e) {
                channel.failed(clock.instant());
                last = e;
            }
        }
        // last == null, если все каналы выключены и не пробовался ни один
        throw new NotificationFailedException("Не доставлено ни по одному каналу", last);
    }

    /** Канал и его состояние: сколько неудач подряд и до какого момента выключен. */
    private static final class Channel {

        private final Notifier notifier;
        private int failuresInRow = 0;
        private Instant offUntil = Instant.MIN;

        private Channel(Notifier notifier) {
            this.notifier = notifier;
        }

        /** Ровно через минуту канал уже включён. */
        private boolean switchedOff(Instant now) {
            return now.isBefore(offUntil);
        }

        private void succeeded() {
            failuresInRow = 0;
        }

        private void failed(Instant now) {
            failuresInRow++;
            if (failuresInRow == FAILURES_TO_SWITCH_OFF) {
                offUntil = now.plus(SWITCHED_OFF_FOR);
                failuresInRow = 0;
            }
        }
    }
}
