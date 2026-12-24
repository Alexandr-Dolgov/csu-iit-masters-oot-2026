package ru.csu.iit.master2026.oot.hw02orderflow.app;

import ru.csu.iit.master2026.oot.hw02orderflow.domain.Money;
import ru.csu.iit.master2026.oot.hw02orderflow.domain.Order;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * А4. FallbackNotifier — запасные каналы.
 */
public final class FallbackNotifier implements Notifier {

    private final List<Notifier> channels;
    private final Clock clock;
    private final List<ChannelState> states;

    private static final class ChannelState {
        int failures = 0;
        Instant blockedUntil = null;
    }

    public FallbackNotifier(List<Notifier> channels, Clock clock) {
        if (channels == null || channels.isEmpty()) {
            throw new IllegalArgumentException("Channels list cannot be null or empty");
        }
        this.channels = List.copyOf(channels);
        this.clock = Objects.requireNonNull(clock, "clock не должен быть null");
        this.states = new ArrayList<>();
        for (int i = 0; i < channels.size(); i++) {
            states.add(new ChannelState());
        }
    }

    private Instant now() {
        return clock.instant();
    }

    private void executeWithFallback(ThrowingConsumer action) {
        Instant currentTime = now();
        NotificationFailedException lastException = null;

        for (int i = 0; i < channels.size(); i++) {
            ChannelState state = states.get(i);
            if (state.blockedUntil != null) {
                if (currentTime.isBefore(state.blockedUntil)) {
                    continue; // Skip blocked channel
                } else {
                    // Unblock and reset counter
                    state.blockedUntil = null;
                    state.failures = 0;
                }
            }

            Notifier channel = channels.get(i);
            try {
                action.accept(channel);
                // Success: reset failures
                state.failures = 0;
                state.blockedUntil = null;
                return; // Delivered successfully
            } catch (NotificationFailedException e) {
                lastException = e;
                state.failures++;
                if (state.failures >= 3) {
                    state.blockedUntil = currentTime.plus(Duration.ofMinutes(1));
                }
            }
        }

        if (lastException != null) {
            throw lastException;
        } else {
            throw new NotificationFailedException("All fallback channels failed");
        }
    }

    @FunctionalInterface
    private interface ThrowingConsumer {
        void accept(Notifier notifier) throws NotificationFailedException;
    }

    @Override
    public void orderPlaced(Order order) {
        executeWithFallback(n -> n.orderPlaced(order));
    }

    @Override
    public void orderPaid(Order order) {
        executeWithFallback(n -> n.orderPaid(order));
    }

    @Override
    public void orderShipped(Order order) {
        executeWithFallback(n -> n.orderShipped(order));
    }

    @Override
    public void orderCancelled(Order order, Money refund) {
        executeWithFallback(n -> n.orderCancelled(order, refund));
    }
}
