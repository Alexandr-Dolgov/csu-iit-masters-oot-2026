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
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/** Не больше {@code perMinute} запросов с одним ключом за календарную минуту. */
public final class RateLimitFilter implements Filter {

    static final String KEY_HEADER = "X-Api-Key";
    static final String RETRY_AFTER = "Retry-After";

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Window> windows = new HashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String key = httpRequest.getHeader(KEY_HEADER);
        ZonedDateTime now = ZonedDateTime.now(clock);
        ZonedDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);

        Window window = windows.get(key);
        if (window == null || !window.minute.equals(minute)) {
            window = new Window(minute, 0);
            windows.put(key, window);
        }
        if (window.count >= perMinute) {
            httpResponse.setStatus(429);
            httpResponse.setHeader(RETRY_AFTER, Integer.toString(60 - now.getSecond()));
            return;
        }
        window.count++;
        chain.doFilter(request, response);
    }

    private static final class Window {
        private final ZonedDateTime minute;
        private int count;

        private Window(ZonedDateTime minute, int count) {
            this.minute = minute;
            this.count = count;
        }
    }
}
