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
import java.util.function.Consumer;

/** Журнал: строка на запрос, когда ответ уже известен, — {@code 10:00:45 GET /orders/ORD-1 200 req-7}. */
public final class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // Пока цепочка не вернулась нормально, считаем, что запрос закончился ошибкой
        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        try {
            chain.doFilter(request, response);
            // Граница: выше — «до» обработки, ниже — «после»
            status = ((HttpServletResponse) response).getStatus();
        } finally {
            log.accept(line((HttpServletRequest) request, status));
        }
    }

    private String line(HttpServletRequest request, int status) {
        Object id = request.getAttribute(RequestIdFilter.ATTRIBUTE);
        return LocalTime.now(clock).format(TIME) + " " + request.getMethod() + " " + request.getRequestURI()
                + " " + status + " " + (id == null ? "-" : id);
    }
}
