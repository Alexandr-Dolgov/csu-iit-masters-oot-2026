package ru.csu.iit.master2026.oot.hw02web.filter;

import com.sun.net.httpserver.Request;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

public class RateLimitFilter implements Filter {

    private final Clock clock;
    private final int perMinute;

    private final Map<String, RequestCount> requests = new HashMap<>();

    public RateLimitFilter(Clock clock, int perMinute) {
        this.clock = clock;
        this.perMinute = perMinute;
    }

    private static class RequestCount {
        Instant minute;
        int count;

        RequestCount(Instant minute) {
            this.minute = minute;
            this.count = 0;
        }
    }

    @Override
    public synchronized void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String apiKey = httpRequest.getHeader("X-Api-Key");

        Instant now = clock.instant();
        Instant currentMinute = now.truncatedTo(ChronoUnit.MINUTES);

        RequestCount requestCount = requests.computeIfAbsent(apiKey, key -> new RequestCount(currentMinute));

        if (!requestCount.minute.equals(currentMinute)) {
            requestCount.minute = currentMinute;
            requestCount.count = 0;
        }

        if (requestCount.count >= perMinute) {
            int seconds = 60 - now.atZone(clock.getZone()).getSecond();

            httpResponse.setStatus(429);
            httpResponse.setHeader("Retry-After", String.valueOf(seconds));
            httpResponse.setContentType("text/plain;charset=UTF-8");
            return;
        }

        requestCount.count++;

        chain.doFilter(request, response);
    }
}
