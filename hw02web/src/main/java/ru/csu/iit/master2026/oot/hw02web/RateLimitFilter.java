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
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimitFilter implements Filter {

    public static final String HEADER = "X-Api-Key";
    private static final int SC_TOO_MANY_REQUESTS = 429;

    private record WindowKey(String apiKey, LocalDateTime minute) {}

    private final Clock clock;
    private final int perMinute;
    private final Map<WindowKey, AtomicInteger> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = Objects.requireNonNull(clock);
        if (perMinute <= 0) {
            throw new IllegalArgumentException("perMinute должен быть положительным");
        }
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String apiKey = req.getHeader(HEADER);
        String bucketKey = (apiKey != null && !apiKey.isBlank()) ? apiKey : "no-key";

        Instant nowInstant = clock.instant();
        LocalDateTime now = LocalDateTime.ofInstant(nowInstant, clock.getZone());
        LocalDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);

        int count = counters
                .computeIfAbsent(new WindowKey(bucketKey, minute), k -> new AtomicInteger())
                .incrementAndGet();

        if (count > perMinute) {
            LocalDateTime nextMinute = minute.plusMinutes(1);
            long retryAfterSeconds = Math.max(1, Duration.between(now, nextMinute).getSeconds());
            resp.setStatus(SC_TOO_MANY_REQUESTS);
            resp.setHeader("Retry-After", Long.toString(retryAfterSeconds));
            return;
        }

        chain.doFilter(request, response);
    }
}
