package ru.csu.iit.master2026.oot.hw02web.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;

public class AccessLogFilter implements Filter {

    private final Clock clock;
    private final Consumer<String> log;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        try {
            chain.doFilter(request, response);
        }
        catch (IOException | ServletException | RuntimeException e) {
            httpResponse.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            throw e;
        }
        finally {
            String time = clock.instant().atZone(clock.getZone()).format(FORMATTER);

            String method = httpRequest.getMethod();
            String path = httpRequest.getRequestURI();
            int status = httpResponse.getStatus();

            Object requestId = httpRequest.getAttribute("requestId");
            String id = requestId == null ? "-" : requestId.toString();

            log.accept(time + " " + method + " " + path + " " + status + " " + id);
        }
    }
}
