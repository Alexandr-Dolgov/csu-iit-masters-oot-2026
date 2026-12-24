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
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Пишет строку журнала доступа ПОСЛЕ обработки запроса:
 * {@code 10:00:45 GET /orders/ORD-1 200 req-7}.
 * Если дальше по цепочке вылетело исключение — статус {@code 500}, исключение пробрасывается.
 */
public final class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.log = Objects.requireNonNull(log, "log must not be null");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (RuntimeException | ServletException | IOException e) {
            failed = true;
            throw e;
        } finally {
            if (!failed) {
                status = res.getStatus();
            }
            Object attr = req.getAttribute(RequestIdFilter.ATTRIBUTE);
            String requestId = attr != null ? attr.toString() : "-";
            String time = LocalTime.now(clock).format(TIME_FORMAT);
            log.accept("%s %s %s %d %s".formatted(time, req.getMethod(), req.getRequestURI(), status, requestId));
        }
    }
}
