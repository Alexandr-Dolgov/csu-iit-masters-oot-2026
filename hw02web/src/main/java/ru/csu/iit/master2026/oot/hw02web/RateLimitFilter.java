package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public final class RateLimitFilter extends HttpFilter {
    private final Clock clock;
    private final int perMinute;
    private final Map<String, Integer> counts = new HashMap<>();
    private ZonedDateTime currentMinute;

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        int retryAfter = checkLimit(request.getHeader("X-Api-Key"));
        if (retryAfter > 0) {
            response.setStatus(429);
            response.setIntHeader("Retry-After", retryAfter);
            return;
        }
        chain.doFilter(request, response);
    }

    private synchronized int checkLimit(String key) {
        ZonedDateTime now = ZonedDateTime.now(clock);
        ZonedDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);
        if (!minute.equals(currentMinute)) {
            counts.clear();
            currentMinute = minute;
        }

        int count = counts.getOrDefault(key, 0);
        if (count >= perMinute) {
            return 60 - now.getSecond();
        }
        counts.put(key, count + 1);
        return 0;
    }
}
