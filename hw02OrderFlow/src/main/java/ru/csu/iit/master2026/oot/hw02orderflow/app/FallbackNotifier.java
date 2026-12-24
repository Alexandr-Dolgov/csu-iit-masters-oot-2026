package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Запасные каналы с временным отключением сбойного канала (failover + circuit breaker).
 *
 * <p>Пробует каналы по порядку до первого успешного. После {@value #FAILURE_LIMIT} неудач подряд
 * канал отключается на {@value #COOLDOWN_MINUTES} мин. от момента последней неудачи.
 */
public final class FallbackNotifier implements Notifier {

    private static final int FAILURE_LIMIT = 3;
    private static final Duration COOLDOWN = Duration.ofMinutes(1);
    private static final long COOLDOWN_MINUTES = COOLDOWN.toMinutes();

    private final List<ChannelState> channels;
    private final Clock clock;

    public FallbackNotifier(List<Notifier> channels, Clock clock) {
        if (channels == null || channels.isEmpty()) {
            throw new IllegalArgumentException("Список каналов не может быть пустым");
        }
        this.channels = channels.stream()
                .map(c -> new ChannelState(Objects.requireNonNull(c, "channel must not be null")))
                .toList();
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void orderPlaced(Order order) {
        deliver(n -> n.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        deliver(n -> n.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        deliver(n -> n.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        deliver(n -> n.orderCancelled(order, refund));
    }

    private void deliver(Consumer<Notifier> call) {
        Instant now = clock.instant();
        NotificationFailedException lastFailure = null;
        for (ChannelState channel : channels) {
            if (channel.isDisabledAt(now)) {
                continue;
            }
            try {
                call.accept(channel.notifier);
                channel.recordSuccess();
                return;
            } catch (NotificationFailedException e) {
                lastFailure = e;
                channel.recordFailure(now);
            }
        }
        if (lastFailure != null) {
            throw lastFailure;
        }
        throw new NotificationFailedException("Нет доступных каналов уведомлений");
    }

    private static final class ChannelState {
        private final Notifier notifier;
        private int consecutiveFailures = 0;
        private Instant disabledUntil = null;

        private ChannelState(Notifier notifier) {
            this.notifier = notifier;
        }

        private boolean isDisabledAt(Instant now) {
            if (disabledUntil == null) {
                return false;
            }
            if (now.isBefore(disabledUntil)) {
                return true;
            }
            // Прошла минута — возвращаем канал в работу и начинаем счёт неудач заново.
            disabledUntil = null;
            consecutiveFailures = 0;
            return false;
        }

        private void recordSuccess() {
            consecutiveFailures = 0;
            disabledUntil = null;
        }

        private void recordFailure(Instant now) {
            consecutiveFailures++;
            if (consecutiveFailures >= FAILURE_LIMIT) {
                disabledUntil = now.plus(COOLDOWN);
            }
        }
    }
}
