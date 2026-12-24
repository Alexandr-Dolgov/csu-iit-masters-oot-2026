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

/** Фильтр журнала: после обработки запроса пишет строку лога. */
public final class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        } catch (Exception e) {
            httpResp.setStatus(500);
            throw e;
        } finally {
            String time = LocalTime.now(clock).format(TIME_FORMAT);
            String method = httpReq.getMethod();
            String path = httpReq.getRequestURI();
            int status = httpResp.getStatus();
            String requestId = (String) request.getAttribute("requestId");
            if (requestId == null) {
                requestId = "-";
            }

            log.accept(time + " " + method + " " + path + " " + status + " " + requestId);
        }
    }
}