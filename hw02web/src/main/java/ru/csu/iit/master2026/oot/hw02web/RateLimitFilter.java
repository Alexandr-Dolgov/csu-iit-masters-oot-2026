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

/** Считает запросы отдельно для каждого API-ключа в пределах текущей минуты. */
public final class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Integer> counts = new HashMap<>();
    private ZonedDateTime minute;

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String key = ((HttpServletRequest) request).getHeader(ApiKeyFilter.HEADER);
        long retryAfter = retryAfter(key);
        if (retryAfter != 0) {
            HttpServletResponse http = (HttpServletResponse) response;
            http.setStatus(429);
            http.setHeader("Retry-After", Long.toString(retryAfter));
            return;
        }
        chain.doFilter(request, response);
    }

    private synchronized long retryAfter(String key) {
        ZonedDateTime now = ZonedDateTime.now(clock);
        ZonedDateTime currentMinute = now.truncatedTo(ChronoUnit.MINUTES);
        if (!currentMinute.equals(minute)) {
            counts.clear();
            minute = currentMinute;
        }

        int used = counts.getOrDefault(key, 0);
        if (used >= perMinute) {
            return 60 - now.getSecond();
        }
        counts.put(key, used + 1);
        return 0;
    }
}
