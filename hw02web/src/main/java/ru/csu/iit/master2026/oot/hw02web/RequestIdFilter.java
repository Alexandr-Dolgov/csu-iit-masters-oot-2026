package ru.csu.iit.master2026.oot.hw02web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Objects;
import java.util.function.Supplier;

public final class RequestIdFilter implements Filter {

    private static final String HEADER_NAME = "X-Request-Id";
    private static final String ATTRIBUTE_NAME = "requestId";

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = Objects.requireNonNull(ids);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String requestId = httpRequest.getHeader(HEADER_NAME);
        if (requestId == null) {
            requestId = ids.get();
        }

        httpRequest.setAttribute(ATTRIBUTE_NAME, requestId);
        httpResponse.setHeader(HEADER_NAME, requestId);

        chain.doFilter(request, response);
    }
}