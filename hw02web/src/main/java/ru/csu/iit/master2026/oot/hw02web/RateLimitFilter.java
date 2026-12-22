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
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = Objects.requireNonNull(clock);
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        Instant now = clock.instant();
        long epochSecond = now.getEpochSecond();
        long minute = Math.floorDiv(epochSecond, 60);

        String key = request.getHeader(ApiKeyFilter.HEADER);
        String bucket = key == null ? "" : key;

        AtomicBoolean allowed = new AtomicBoolean(true);
        windows.compute(bucket, (k, window) -> {
            if (window == null || window.minute != minute) {
                window = new Window(minute);
            }
            if (window.count >= perMinute) {
                allowed.set(false);
                return window;
            }
            window.count++;
            return window;
        });

        if (!allowed.get()) {
            long retryAfter = 60 - Math.floorMod(epochSecond, 60);
            response.setStatus(429);
            response.setHeader("Retry-After", Long.toString(retryAfter));
            return;
        }

        chain.doFilter(request, response);
    }

    private static final class Window {
        final long minute;
        int count;

        Window(long minute) {
            this.minute = minute;
        }
    }
}
