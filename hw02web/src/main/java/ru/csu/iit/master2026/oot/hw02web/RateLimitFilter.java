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
import java.util.HashMap;
import java.util.Map;

/** Не больше perMinute запросов с одним ключом за календарную минуту. */
public final class RateLimitFilter implements Filter {

    private static final String HEADER = "X-Api-Key";

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Window> windows = new HashMap<>();

    private record Window(long minute, int count) {
    }

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String key = httpRequest.getHeader(HEADER);
        if (key == null) {
            key = "";
        }

        Instant now = clock.instant();
        long minute = Math.floorDiv(now.getEpochSecond(), 60);
        boolean allowed;
        synchronized (windows) {
            Window window = windows.get(key);
            if (window == null || window.minute != minute) {
                windows.put(key, new Window(minute, 1));
                allowed = true;
            } else if (window.count < perMinute) {
                windows.put(key, new Window(minute, window.count + 1));
                allowed = true;
            } else {
                allowed = false;
            }
        }

        if (!allowed) {
            httpResponse.setStatus(429);
            long retryAfter = 60 - Math.floorMod(now.getEpochSecond(), 60);
            httpResponse.setHeader("Retry-After", Long.toString(retryAfter));
            return;
        }

        chain.doFilter(request, response);
    }
}
