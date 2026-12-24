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
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Ограничивает число запросов с одним {@code X-Api-Key} за календарную минуту.
 * Сверх лимита — ответ 429 с заголовком {@code Retry-After} (целых секунд до следующей минуты).
 */
public final class RateLimitFilter implements Filter {

    private static final int TOO_MANY_REQUESTS = 429;

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Window> windows = new HashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        if (perMinute < 1) {
            throw new IllegalArgumentException("perMinute >= 1: " + perMinute);
        }
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String key = req.getHeader(ApiKeyFilter.HEADER);
        Instant now = clock.instant();
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);

        Window window = windows.get(key);
        if (window == null || !window.minute.equals(minute)) {
            window = new Window(minute, 0);
            windows.put(key, window);
        }

        if (window.count >= perMinute) {
            Instant nextMinute = minute.plus(Duration.ofMinutes(1));
            long retryAfter = Duration.between(now, nextMinute).toSeconds();
            res.setStatus(TOO_MANY_REQUESTS);
            res.setHeader("Retry-After", String.valueOf(retryAfter));
            return;
        }

        window.count++;
        chain.doFilter(request, response);
    }

    private static final class Window {
        private final Instant minute;
        private int count;

        private Window(Instant minute, int count) {
            this.minute = minute;
            this.count = count;
        }
    }
}
