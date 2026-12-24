package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.function.Supplier;

/** Номер запроса: из заголовка {@code X-Request-Id} или из {@code ids}. */
public final class RequestIdFilter implements Filter {

    static final String HEADER = "X-Request-Id";
    static final String ATTRIBUTE = "requestId";

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = ids;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestId = httpRequest.getHeader(HEADER);
        if (requestId == null) {
            requestId = ids.get();
        }
        httpRequest.setAttribute(ATTRIBUTE, requestId);
        httpResponse.setHeader(HEADER, requestId);
        chain.doFilter(request, response);
    }
}
