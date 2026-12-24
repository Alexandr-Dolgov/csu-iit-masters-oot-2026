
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
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public class RateLimitFilter implements Filter {

    private static final String API_KEY_HEADER = "X-Api-Key";

    private final Clock clock;
    private final int perMinute;

    private final Map<String, Integer> requestCounts = new HashMap<>();

    private Instant currentMinute;

    public RateLimitFilter(Clock clock, int perMinute) {
        if (perMinute < 1) {
            throw new IllegalArgumentException("perMinute должен быть положительным");
        }

        this.clock = clock;
        this.perMinute = perMinute;
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String apiKey = httpRequest.getHeader(API_KEY_HEADER);

        Instant now = clock.instant();
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);

        if (!minute.equals(currentMinute)) {
            currentMinute = minute;
            requestCounts.clear();
        }

        int count = requestCounts.getOrDefault(apiKey, 0);

        if (count >= perMinute) {
            Instant nextMinute = minute.plus(1, ChronoUnit.MINUTES);
            long retryAfter = Duration.between(now, nextMinute).getSeconds();

            httpResponse.setStatus(429);
            httpResponse.setHeader("Retry-After", String.valueOf(retryAfter));
            httpResponse.setContentType("text/plain;charset=UTF-8");
            httpResponse.getWriter().write("Слишком много запросов");
            return;
        }

        requestCounts.put(apiKey, count + 1);

        chain.doFilter(request, response);
    }
}
