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
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Журнал доступа: после обработки пишет строку
 * {@code 10:00:45 GET /orders/ORD-1 200 req-7}.
 * Если цепочка бросила исключение — ставит статус 500 и пробрасывает его дальше.
 */
public final class AccessLogFilter implements Filter {

    private final Clock clock;
    private final Consumer<String> log;
    private final DateTimeFormatter timeFormat;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = Objects.requireNonNull(clock);
        this.log = Objects.requireNonNull(log);
        this.timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(clock.getZone());
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException | Error e) {
            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            throw e;
        } finally {
            Object requestId = req.getAttribute("requestId");
            String line = timeFormat.format(Instant.now(clock)) + " "
                    + req.getMethod() + " "
                    + req.getRequestURI() + " "
                    + res.getStatus() + " "
                    + (requestId == null ? "-" : requestId);
            log.accept(line);
        }
    }
}
