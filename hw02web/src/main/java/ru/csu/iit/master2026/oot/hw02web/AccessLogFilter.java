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

public class AccessLogFilter implements Filter {

    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        boolean completed = false;

        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            int status = completed ? res.getStatus() : 500;

            Object attribute = req.getAttribute("requestId");
            String id = attribute == null ? "-" : attribute.toString();

            String time = LocalTime.now(clock).format(FORMAT);

            log.accept(time + " "
                    + req.getMethod() + " "
                    + req.getRequestURI() + " "
                    + status + " "
                    + id);
        }
    }
}