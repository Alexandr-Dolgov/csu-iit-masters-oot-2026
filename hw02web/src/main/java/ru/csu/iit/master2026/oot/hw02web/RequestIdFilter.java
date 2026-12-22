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

/** Номер запроса: из заголовка X-Request-Id или сгенерированный. Кладёт в атрибут и заголовок ответа. */
public class RequestIdFilter implements Filter {

    public static final String ATTRIBUTE = "requestId";
    public static final String HEADER = "X-Request-Id";

    private final Supplier<String> ids;

    public RequestIdFilter(Supplier<String> ids) {
        this.ids = ids;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String id = httpRequest.getHeader(HEADER);
        if (id == null || id.isBlank()) {
            id = ids.get();
        }
        httpRequest.setAttribute(ATTRIBUTE, id);
        httpResponse.setHeader(HEADER, id);
        chain.doFilter(request, response);
    }
}