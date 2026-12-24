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
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

/** Журнал доступа: после обработки пишет время, метод, путь, статус, requestId. */
public final class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        try {
            chain.doFilter(req, res);
            writeLog(request, response.getStatus());
        } catch (Exception e) {
            writeLog(request, 500);
            throw e;
        }
    }

    private void writeLog(HttpServletRequest request, int status) {
        Object id = request.getAttribute("requestId");
        String requestId = id == null ? "-" : id.toString();
        String time = clock.instant().atZone(clock.getZone()).format(TIME);
        log.accept(time + " " + request.getMethod() + " " + request.getRequestURI()
                + " " + status + " " + requestId);
    }
}