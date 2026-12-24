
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

    private static final String REQUEST_ID_ATTRIBUTE = "requestId";

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss");

    private final Clock clock;
    private final Consumer<String> log;

    public AccessLogFilter(Clock clock, Consumer<String> log) {
        this.clock = clock;
        this.log = log;
    }

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;

        try {
            chain.doFilter(request, response);
            status = httpResponse.getStatus();
        } finally {
            String time = TIME_FORMAT.format(
                    clock.instant().atZone(clock.getZone())
            );

            String method = httpRequest.getMethod();
            String uri = httpRequest.getRequestURI();

            Object requestIdAttribute =
                    httpRequest.getAttribute(REQUEST_ID_ATTRIBUTE);

            String requestId = requestIdAttribute == null
                    ? "-"
                    : requestIdAttribute.toString();

            log.accept(
                    time + " " + method + " " + uri + " "
                            + status + " " + requestId
            );
        }
    }
}
