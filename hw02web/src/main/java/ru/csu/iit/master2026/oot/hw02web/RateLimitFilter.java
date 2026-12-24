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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Фильтр лимита запросов: не больше perMinute запросов с одним ключом за календарную минуту.
 * Календарная минута — это интервал [HH:MM:00, HH:MM:59].
 */
public final class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;

    /** Ключ → (минута, счётчик запросов в этой минуте). */
    private final Map<String, MinuteCounter> counters = new ConcurrentHashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        String apiKey = httpReq.getHeader("X-Api-Key");
        if (apiKey == null) {
            // Без ключа — пропускаем (ApiKeyFilter сам разберётся)
            chain.doFilter(request, response);
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        int currentMinute = now.getHour() * 60 + now.getMinute();

        MinuteCounter counter = counters.computeIfAbsent(apiKey, k -> new MinuteCounter(currentMinute));

        // Если минута сменилась — сбрасываем счётчик
        if (counter.minute != currentMinute) {
            counter.minute = currentMinute;
            counter.count.set(0);
        }

        int currentCount = counter.count.incrementAndGet();
        if (currentCount > perMinute) {
            // Превышен лимит
            int secondsUntilNextMinute = 60 - now.getSecond();
            httpResp.setStatus(429);
            httpResp.setContentType("text/plain;charset=UTF-8");
            httpResp.setHeader("Retry-After", String.valueOf(secondsUntilNextMinute));
            httpResp.getWriter().write("Слишком много запросов");
            return;
        }

        chain.doFilter(request, response);
    }

    /** Счётчик запросов в конкретной календарной минуте. */
    private static final class MinuteCounter {
        volatile int minute;
        final AtomicInteger count = new AtomicInteger(0);

        MinuteCounter(int minute) {
            this.minute = minute;
        }
    }
}