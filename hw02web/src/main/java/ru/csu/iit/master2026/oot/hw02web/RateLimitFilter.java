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

/** Не больше perMinute запросов с одним ключом за календарную минуту. Сверх лимита — 429. */
public final class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Integer> counts = new HashMap<>();
    private Instant currentMinute;

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
        this.currentMinute = clock.instant().truncatedTo(ChronoUnit.MINUTES);
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String key = request.getHeader("X-Api-Key");
        if (key == null) {
            chain.doFilter(req, res);
            return;
        }
        Instant now = clock.instant();
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);
        if (!minute.equals(currentMinute)) {
            counts.clear();
            currentMinute = minute;
        }
        int count = counts.getOrDefault(key, 0);
        if (count >= perMinute) {
            response.setStatus(429);
            long secondsToNextMinute = Duration.between(now, minute.plus(1, ChronoUnit.MINUTES)).getSeconds();
            response.setHeader("Retry-After", Long.toString(secondsToNextMinute));
            return;
        }
        counts.put(key, count + 1);
        chain.doFilter(req, res);
    }
}