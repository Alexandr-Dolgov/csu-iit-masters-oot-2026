package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Не больше {@code perMinute} запросов с одним ключом API за календарную минуту по часам {@code clock}.
 * Сверх лимита — 429 и {@code Retry-After}: сколько целых секунд осталось до следующей минуты.
 */
public final class RateLimitFilter implements Filter {

    private static final String HEADER = "X-Api-Key";

    private final Clock clock;
    private final int perMinute;
    private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = Objects.requireNonNull(clock);
        if (perMinute < 1) {
            throw new IllegalArgumentException("perMinute должно быть не меньше 1");
        }
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String header = req.getHeader(HEADER);
        String key = header == null ? "" : header;

        Instant now = clock.instant();
        long minute = Math.floorDiv(now.getEpochSecond(), 60);
        Window window = windows.compute(key, (ignored, old) ->
                old == null || old.minute() != minute
                        ? new Window(minute, 1)
                        : new Window(minute, old.count() + 1));

        if (window.count() > perMinute) {
            int secondsToNextMinute = 60 - now.atZone(clock.getZone()).getSecond();
            res.setStatus(429);
            res.setHeader("Retry-After", Integer.toString(secondsToNextMinute));
            return;
        }

        chain.doFilter(request, response);
    }

    private record Window(long minute, int count) {
    }
}
