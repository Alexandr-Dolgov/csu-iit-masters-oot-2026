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
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;

    private final Map<String, Bucket> counters = new HashMap<>();

    private record Bucket(Instant minute, int count) {
    }

    public RateLimitFilter(Clock clock, int perMinute) {
        if (perMinute < 1) {
            throw new IllegalArgumentException(
                    "Лимит должен быть больше нуля");
        }

        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String key = req.getHeader("X-Api-Key");

        ZonedDateTime now = ZonedDateTime.now(clock);
        ZonedDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);

        if (!allow(key, minute.toInstant())) {
            Duration remaining = Duration.between(
                    now.toInstant(),
                    minute.plusMinutes(1).toInstant());

            long seconds = remaining.getSeconds()
                    + (remaining.getNano() > 0 ? 1 : 0);

            res.setStatus(429);
            res.setHeader("Retry-After", Long.toString(seconds));
            return;
        }

        chain.doFilter(request, response);
    }

    private synchronized boolean allow(String key, Instant minute) {
        Bucket bucket = counters.get(key);

        if (bucket == null || !bucket.minute().equals(minute)) {
            counters.put(key, new Bucket(minute, 1));
            return true;
        }

        if (bucket.count() >= perMinute) {
            return false;
        }

        counters.put(key, new Bucket(minute, bucket.count() + 1));
        return true;
    }
}