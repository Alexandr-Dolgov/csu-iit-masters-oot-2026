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

/** После обработки запроса пишет строку журнала: время, метод, путь, статус, requestId. */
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
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        boolean failed = false;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            failed = true;
            throw e;
        } finally {
            int status = failed ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : httpResponse.getStatus();
            Object requestId = httpRequest.getAttribute(RequestIdFilter.ATTRIBUTE);
            log.accept(LocalTime.now(clock).format(TIME)
                    + " " + httpRequest.getMethod()
                    + " " + httpRequest.getRequestURI()
                    + " " + status
                    + " " + (requestId == null ? "-" : requestId));
        }
    }
}
