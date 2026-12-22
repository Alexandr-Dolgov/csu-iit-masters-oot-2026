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
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/** Не больше perMinute запросов с одним ключом за календарную минуту. Сверх лимита — 429. */
public class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Integer> counts = new HashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String key = httpRequest.getHeader(ApiKeyFilter.HEADER);
        Instant now = clock.instant();
        long minute = now.truncatedTo(ChronoUnit.MINUTES).getEpochSecond();

        // Сбрасываем счётчики при смене минуты
        String bucket = key + "@" + minute;
        int count = counts.merge(bucket, 1, Integer::sum);
        if (count > perMinute) {
            long secondsToNextMinute = 60 - (now.getEpochSecond() % 60);
            httpResponse.setStatus(429);
            httpResponse.setHeader("Retry-After", String.valueOf(secondsToNextMinute));
            return;
        }
        chain.doFilter(request, response);
    }
}