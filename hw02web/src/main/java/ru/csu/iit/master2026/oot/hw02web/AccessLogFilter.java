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

/** Журнал доступа: после обработки запроса пишет строку с временем, методом, путём, статусом, requestId. */
public class AccessLogFilter implements Filter {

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

        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            httpResponse.setStatus(500);
            log.accept(line(httpRequest, httpResponse));
            throw e;
        }
        log.accept(line(httpRequest, httpResponse));
    }

    private String line(HttpServletRequest request, HttpServletResponse response) {
        String requestId = (String) request.getAttribute(RequestIdFilter.ATTRIBUTE);
        if (requestId == null) {
            requestId = "-";
        }
        return LocalTime.now(clock).format(TIME) + " "
                + request.getMethod() + " "
                + request.getRequestURI() + " "
                + response.getStatus() + " "
                + requestId;
    }
}