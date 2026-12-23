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

public class AccessLogFilter implements Filter {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException exception) {
            httpResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            writeLog(httpRequest, httpResponse);
            throw exception;
        }

        writeLog(httpRequest, httpResponse);
    }

    private void writeLog(HttpServletRequest request, HttpServletResponse response) {
        String requestId = (String) request.getAttribute("requestId");
        if (requestId == null) {
            requestId = "-";
        }

        String time = TIME_FORMAT.format(clock.instant().atZone(clock.getZone()));

        log.accept(time + " "
                + request.getMethod() + " "
                + request.getRequestURI() + " "
                + response.getStatus() + " "
                + requestId);
    }
}