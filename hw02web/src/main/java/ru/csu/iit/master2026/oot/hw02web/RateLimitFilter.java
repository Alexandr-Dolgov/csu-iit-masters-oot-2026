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
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/**
 * Не больше {@code perMinute} запросов с одним ключом за календарную минуту.
 * Один фильтр обслуживает все запросы сразу, поэтому счётчики меняются под замком.
 */
public final class RateLimitFilter implements Filter {

    private static final int TOO_MANY_REQUESTS = 429;

    private final Clock clock;
    private final int perMinute;
    /** Счётчики только текущей минуты: с новой минутой прежние не нужны, память не растёт. */
    private final Map<String, Integer> counts = new HashMap<>();
    private LocalDateTime currentMinute;

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        LocalDateTime now = LocalDateTime.now(clock);
        if (!admit(((HttpServletRequest) request).getHeader(ApiKeyFilter.HEADER), now)) {
            HttpServletResponse http = (HttpServletResponse) response;
            http.setStatus(TOO_MANY_REQUESTS);
            http.setHeader("Retry-After", String.valueOf(60 - now.getSecond()));
            return;
        }
        chain.doFilter(request, response);
    }

    /** Запросы без ключа считаются вместе: HashMap допускает ключ null. */
    private synchronized boolean admit(String key, LocalDateTime now) {
        LocalDateTime minute = now.truncatedTo(ChronoUnit.MINUTES);
        if (!minute.equals(currentMinute)) {
            currentMinute = minute;
            counts.clear();
        }
        int used = counts.getOrDefault(key, 0);
        if (used >= perMinute) {
            return false;
        }
        counts.put(key, used + 1);
        return true;
    }
}
