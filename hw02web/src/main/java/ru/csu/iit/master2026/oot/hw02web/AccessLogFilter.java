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

public final class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = Objects.requireNonNull(clock);
        this.log = Objects.requireNonNull(log);
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException | Error e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            write(request, 500);
            throw e;
        }

        write(request, response.getStatus());
    }

    private void write(HttpServletRequest request, int status) {
        Object attr = request.getAttribute(RequestIdFilter.ATTRIBUTE);
        String requestId = attr == null ? "-" : attr.toString();

        String line = LocalTime.now(clock).format(TIME)
                + " " + request.getMethod()
                + " " + request.getRequestURI()
                + " " + status
                + " " + requestId;

        log.accept(line);
    }
}
