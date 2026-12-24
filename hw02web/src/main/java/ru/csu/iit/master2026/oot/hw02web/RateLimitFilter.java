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
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;
    private final Map<String, Window> windows = new HashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = Objects.requireNonNull(clock);

        if (perMinute < 1) {
            throw new IllegalArgumentException("perMinute должен быть больше нуля");
        }

        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String apiKey = httpRequest.getHeader("X-Api-Key");

        LocalDateTime now;
        LocalDateTime currentMinute;
        boolean limitReached;

        synchronized (windows) {
            now = LocalDateTime.now(clock);
            currentMinute = now.truncatedTo(ChronoUnit.MINUTES);

            Window window = windows.computeIfAbsent(apiKey, ignored -> new Window(currentMinute)
            );

            if (!window.minute.equals(currentMinute)) {
                window.minute = currentMinute;
                window.count = 0;
            }

            limitReached = window.count >= perMinute;

            if (!limitReached) {
                window.count++;
            }
        }

        if (limitReached) {
            LocalDateTime nextMinute = currentMinute.plusMinutes(1);
            long seconds = Duration.between(now, nextMinute).getSeconds();

            httpResponse.setStatus(429);
            httpResponse.setHeader("Retry-After", Long.toString(seconds));
            return;
        }

        chain.doFilter(request, response);
    }

    private static final class Window {
        private LocalDateTime minute;
        private int count;

        private Window(LocalDateTime minute) {
            this.minute = minute;
        }
    }
}